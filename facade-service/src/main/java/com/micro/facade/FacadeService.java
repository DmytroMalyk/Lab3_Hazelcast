package com.micro.facade;

import com.micro.grpc.Empty;
import com.micro.grpc.LogRequest;
import com.micro.grpc.LogResponse;
import com.micro.grpc.LoggingServiceGrpc;
import com.micro.grpc.MessagesResponse;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
public class FacadeService {

    private static final Logger log = LoggerFactory.getLogger(FacadeService.class);
    private static final int RETRY_ATTEMPTS = 5;
    private static final long RETRY_DELAY_MS = 1000;

    // Comma-separated list: "host1:grpcPort1,host2:grpcPort2,host3:grpcPort3"
    @Value("${logging.service.addresses:localhost:9090,localhost:9091,localhost:9092}")
    private String loggingAddresses;

    @Value("${messages.service.url:http://localhost:8002/messages}")
    private String messagesServiceUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final Random random = new Random();

    // One stub per logging-service instance
    private final List<LoggingServiceGrpc.LoggingServiceBlockingStub> stubs = new ArrayList<>();
    private final List<String> addresses = new ArrayList<>();

    @PostConstruct
    public void initStubs() {
        for (String addr : loggingAddresses.split(",")) {
            addr = addr.trim();
            String[] parts = addr.split(":");
            String host = parts[0];
            int port = Integer.parseInt(parts[1]);
            ManagedChannel channel = ManagedChannelBuilder
                    .forAddress(host, port)
                    .usePlaintext()
                    .build();
            stubs.add(LoggingServiceGrpc.newBlockingStub(channel));
            addresses.add(addr);
            log.info("[facade-service] Registered logging-service at {}", addr);
        }
    }

    // Pick a random starting stub index, then round-robin on failure
    public void logMessage(String uuid, String msg) {
        LogRequest request = LogRequest.newBuilder()
                .setUuid(uuid)
                .setMsg(msg)
                .build();

        int startIdx = random.nextInt(stubs.size());
        int totalAttempts = 0;

        for (int i = 0; i < stubs.size(); i++) {
            int idx = (startIdx + i) % stubs.size();
            LoggingServiceGrpc.LoggingServiceBlockingStub stub = stubs.get(idx);
            String addr = addresses.get(idx);

            for (int attempt = 1; attempt <= RETRY_ATTEMPTS; attempt++) {
                totalAttempts++;
                try {
                    LogResponse response = stub.logMessage(request);
                    log.info("[facade-service][gRPC] → {} attempt {}: success={} detail='{}'",
                            addr, attempt, response.getSuccess(), response.getDetail());
                    return;
                } catch (StatusRuntimeException e) {
                    log.warn("[facade-service][gRPC] → {} attempt {} FAILED: {} {}",
                            addr, attempt, e.getStatus().getCode(), e.getStatus().getDescription());
                    if (attempt < RETRY_ATTEMPTS) {
                        log.info("[facade-service][gRPC] Retrying in {}ms ...", RETRY_DELAY_MS);
                        try { Thread.sleep(RETRY_DELAY_MS); } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            }
            log.warn("[facade-service][gRPC] Giving up on {}, trying next instance...", addr);
        }
        throw new RuntimeException("All logging-service instances unreachable after " + totalAttempts + " attempts");
    }

    public String fetchLoggedMessages() {
        int startIdx = random.nextInt(stubs.size());

        for (int i = 0; i < stubs.size(); i++) {
            int idx = (startIdx + i) % stubs.size();
            LoggingServiceGrpc.LoggingServiceBlockingStub stub = stubs.get(idx);
            String addr = addresses.get(idx);
            try {
                MessagesResponse response = stub.getMessages(Empty.newBuilder().build());
                log.info("[facade-service][gRPC] GET from {}: {} message(s)", addr, response.getMessagesCount());
                if (response.getMessagesList().isEmpty()) return "(no messages yet)";
                return String.join(", ", response.getMessagesList());
            } catch (StatusRuntimeException e) {
                log.warn("[facade-service][gRPC] GET from {} FAILED: {}, trying next...", addr, e.getStatus());
            }
        }
        return "(all logging-service instances unavailable)";
    }

    @SuppressWarnings("unchecked")
    public String fetchStaticMessage() {
        try {
            var result = restTemplate.getForObject(messagesServiceUrl, java.util.Map.class);
            return result != null ? (String) result.get("message") : "(empty)";
        } catch (Exception e) {
            log.error("[facade-service][HTTP] messages-service error: {}", e.getMessage());
            return "(messages-service unavailable)";
        }
    }
}
