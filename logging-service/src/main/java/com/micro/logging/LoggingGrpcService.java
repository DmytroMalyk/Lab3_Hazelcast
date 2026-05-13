package com.micro.logging;

import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.map.IMap;
import com.micro.grpc.Empty;
import com.micro.grpc.LogRequest;
import com.micro.grpc.LogResponse;
import com.micro.grpc.LoggingServiceGrpc;
import com.micro.grpc.MessagesResponse;

import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;

@GrpcService
public class LoggingGrpcService extends LoggingServiceGrpc.LoggingServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(LoggingGrpcService.class);
    private static final String MAP_NAME = "messages";

    // Injected — do NOT call getMap() here in the field, the client may not be connected yet
    private final HazelcastInstance hazelcast;

    @Value("${spring.application.instance-id:unknown}")
    private String instanceId;

    public LoggingGrpcService(HazelcastInstance hazelcast) {
        this.hazelcast = hazelcast;
    }

    // Lazily fetch the map on every call — safe with async client
    private IMap<String, String> store() {
        return hazelcast.getMap(MAP_NAME);
    }

    @Override
    public void logMessage(LogRequest request, StreamObserver<LogResponse> responseObserver) {
        String uuid = request.getUuid();
        String msg  = request.getMsg();

        // putIfAbsent is atomic and gives us deduplication across the cluster
        String existing = store().putIfAbsent(uuid, msg);
        if (existing != null) {
            log.info("[logging-service][{}] DUPLICATE uuid={} — ignored", instanceId, uuid);
            responseObserver.onNext(
                LogResponse.newBuilder().setSuccess(true).setDetail("duplicate").build()
            );
        } else {
            log.info("[logging-service][{}] Stored uuid={}  msg='{}'", instanceId, uuid, msg);
            responseObserver.onNext(
                LogResponse.newBuilder().setSuccess(true).setDetail("stored").build()
            );
        }
        responseObserver.onCompleted();
    }

    @Override
    public void getMessages(Empty request, StreamObserver<MessagesResponse> responseObserver) {
        List<String> messages = new ArrayList<>(store().values());
        log.info("[logging-service][{}] GetMessages → returning {} message(s)", instanceId, messages.size());
        responseObserver.onNext(
            MessagesResponse.newBuilder().addAllMessages(messages).build()
        );
        responseObserver.onCompleted();
    }
}