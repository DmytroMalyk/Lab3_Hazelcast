package com.micro.logging;

import com.hazelcast.client.HazelcastClient;
import com.hazelcast.client.config.ClientConfig;
import com.hazelcast.client.config.ClientConnectionStrategyConfig;
import com.hazelcast.core.HazelcastInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HazelcastConfig {

    private static final Logger log = LoggerFactory.getLogger(HazelcastConfig.class);

    @Value("${hazelcast.cluster.members:hazelcast-1:5701,hazelcast-2:5701,hazelcast-3:5701}")
    private String clusterMembers;

    @Value("${spring.application.instance-id:unknown}")
    private String instanceId;

    @Bean
    public HazelcastInstance hazelcastInstance() {
        ClientConfig config = new ClientConfig();

        // "dev" is what the Hazelcast server uses by default
        config.setClusterName("dev");

        for (String member : clusterMembers.split(",")) {
            config.getNetworkConfig().addAddress(member.trim());
        }

        // ASYNC_AUTO: client starts up immediately without blocking Spring Boot,
        // and keeps retrying in the background until the cluster is reachable.
        config.getConnectionStrategyConfig()
              .setAsyncStart(true)
              .setReconnectMode(ClientConnectionStrategyConfig.ReconnectMode.ASYNC);

        // Keep retrying for up to 3 minutes
        config.getConnectionStrategyConfig()
              .getConnectionRetryConfig()
              .setClusterConnectTimeoutMillis(180_000)
              .setInitialBackoffMillis(1_000)
              .setMaxBackoffMillis(10_000)
              .setMultiplier(1.5);

        log.info("[{}] Hazelcast client configured for members: {}", instanceId, clusterMembers);
        return HazelcastClient.newHazelcastClient(config);
    }
}