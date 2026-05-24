package backend.academy.linktracker.scrapper;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.lifecycle.Startables;

@Testcontainers
@Import(ValkeyClusterTestConfiguration.class)
public abstract class IntegrationTestContainers {

    static final String VALKEY_PASSWORD = "bitnami";

    private static final Network network = Network.newNetwork();

    protected static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("scrapper")
            .withUsername("postgres")
            .withPassword("postgres")
            .withNetwork(network)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));
    ;

    private static final GenericContainer<?> valkeyNode0 = valkeyNode("valkey-node-0")
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));

    private static final GenericContainer<?> valkeyNode1 = valkeyNode("valkey-node-1")
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));

    private static final GenericContainer<?> valkeyNode2 = valkeyNode("valkey-node-2")
            .withExposedPorts(6379)
            .withEnv("REDISCLI_AUTH", VALKEY_PASSWORD)
            .withEnv("VALKEY_CLUSTER_REPLICAS", "0")
            .withEnv("VALKEY_CLUSTER_CREATOR", "yes")
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));

    private static final Map<String, GenericContainer<?>> valkeyNodes = Map.of(
            "valkey-node-0", valkeyNode0,
            "valkey-node-1", valkeyNode1,
            "valkey-node-2", valkeyNode2);

    @Autowired
    JdbcTemplate jdbcTemplate;

    static {
        postgres.start();
        Startables.deepStart(Stream.of(valkeyNode0, valkeyNode1, valkeyNode2)).join();
        waitForValkeyCluster();
    }

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.cluster.nodes", IntegrationTestContainers::valkeyClusterNodes);
        registry.add("spring.data.redis.password", () -> VALKEY_PASSWORD);
    }

    @BeforeEach
    void cleanDb() {
        jdbcTemplate.execute("""
        TRUNCATE TABLE link_tag, link_chat, tags, links, chats, outbox_events
        RESTART IDENTITY CASCADE
    """);
    }

    static Map<String, GenericContainer<?>> valkeyNodes() {
        return valkeyNodes;
    }

    private static GenericContainer<?> valkeyNode(String alias) {
        return new GenericContainer<>("docker.io/bitnamilegacy/valkey-cluster:8.1.3-debian-12-r3")
                .withNetwork(network)
                .withNetworkAliases(alias)
                .withEnv("VALKEY_PASSWORD", VALKEY_PASSWORD)
                .withEnv("VALKEY_NODES", "valkey-node-0 valkey-node-1 valkey-node-2")
                .withEnv("VALKEY_AOF_ENABLED", "no");
    }

    private static String valkeyClusterNodes() {
        return valkeyNodes.values().stream()
                .map(container -> container.getHost() + ":" + container.getMappedPort(6379))
                .collect(Collectors.joining(","));
    }

    private static void waitForValkeyCluster() {
        try {
            for (int attempt = 0; attempt < 60; attempt++) {
                var result = valkeyNode2.execInContainer("valkey-cli", "-a", VALKEY_PASSWORD, "cluster", "info");
                if (result.getStdout().contains("cluster_state:ok")) {
                    return;
                }
                Thread.sleep(1000);
            }
            throw new IllegalStateException("Valkey cluster did not become ready");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for Valkey cluster", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to check Valkey cluster state", exception);
        }
    }
}
