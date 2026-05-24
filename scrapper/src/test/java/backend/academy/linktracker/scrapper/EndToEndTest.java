package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.lifecycle.Startables;

/**
 * End-to-end тест взаимодействия сервисов Bot и Scrapper.
 */
@Testcontainers
class EndToEndTest {

    static Network network = Network.newNetwork();

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("scrapper")
            .withUsername("postgres")
            .withPassword("postgres")
            .withNetwork(network)
            .withNetworkAliases("postgres")
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));

    ;

    static GenericContainer<?> valkeyNode0 = valkeyNode("valkey-node-0")
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));

    static GenericContainer<?> valkeyNode1 = valkeyNode("valkey-node-1")
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));

    static GenericContainer<?> valkeyNode2 = valkeyNode("valkey-node-2")
            .withEnv("REDISCLI_AUTH", "bitnami")
            .withEnv("VALKEY_CLUSTER_REPLICAS", "0")
            .withEnv("VALKEY_CLUSTER_CREATOR", "yes")
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(60));

    private static GenericContainer<?> valkeyNode(String alias) {
        return new GenericContainer<>("docker.io/bitnamilegacy/valkey-cluster:8.1.3-debian-12-r3")
                .withNetwork(network)
                .withNetworkAliases(alias)
                .withEnv("VALKEY_PASSWORD", "bitnami")
                .withEnv("VALKEY_NODES", "valkey-node-0 valkey-node-1 valkey-node-2")
                .withEnv("VALKEY_AOF_ENABLED", "no");
    }

    static {
        Startables.deepStart(Stream.of(valkeyNode0, valkeyNode1, valkeyNode2)).join();
    }

    @Container
    static GenericContainer<?> scrapper = new GenericContainer<>("linktracker-scrapper:latest")
            .withImagePullPolicy(imageName -> false)
            .withNetwork(network)
            .withNetworkAliases("scrapper")
            .withEnv("SERVER_PORT", "8081")
            .withEnv("APP_CLIENTS_BOT_BASE_URL", "http://bot:8080")
            .withEnv("APP_MESSAGE_TRANSPORT", "http")
            .withEnv("SPRING_TASK_SCHEDULING_ENABLED", "false")
            .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://postgres:5432/scrapper")
            .withEnv("SPRING_DATASOURCE_USERNAME", "postgres")
            .withEnv("SPRING_DATASOURCE_PASSWORD", "postgres")
            .withEnv("SPRING_LIQUIBASE_ENABLED", "true")
            .withEnv("SPRING_LIQUIBASE_CHANGE_LOG", "classpath:db/changelog/master.xml")
            .withEnv("SPRING_DATA_REDIS_CLUSTER_NODES", "valkey-node-0:6379,valkey-node-1:6379,valkey-node-2:6379")
            .withEnv("SPRING_DATA_REDIS_PASSWORD", "bitnami")
            .withExposedPorts(8081)
            .dependsOn(postgres, valkeyNode2)
            .waitingFor(Wait.forHttp("/actuator/health").forPort(8081).withStartupTimeout(Duration.ofSeconds(60)));

    @Container
    static GenericContainer<?> bot = new GenericContainer<>("linktracker-bot:latest")
            .withImagePullPolicy(imageName -> false)
            .withNetwork(network)
            .withNetworkAliases("bot")
            .withEnv("SERVER_PORT", "8080")
            .withEnv("APP_CLIENTS_SCRAPPER_BASE_URL", "http://scrapper:8081")
            .withEnv("APP_TELEGRAM_TOKEN", "test-token")
            .withEnv("SPRING_KAFKA_LISTENER_AUTO_STARTUP", "false")
            .withExposedPorts(8080)
            .waitingFor(Wait.forHttp("/actuator/health").forPort(8080).withStartupTimeout(Duration.ofSeconds(60)));

    /**
     * Регистрирует чат, добавляет ссылку и получает список ссылок.
     */
    @Test
    void registerAddLinkAndListLinks() {
        RestClient scrapperClient = RestClient.builder()
                .baseUrl("http://localhost:" + scrapper.getMappedPort(8081))
                .build();
        scrapperClient.post().uri("/tg-chat/1").retrieve().toBodilessEntity();
        scrapperClient
                .post()
                .uri("/list")
                .header("Tg-Chat-Id", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repository",
                      "tags": []
                    }
                    """)
                .retrieve()
                .toBodilessEntity();
        String response = scrapperClient
                .get()
                .uri("/list")
                .header("Tg-Chat-Id", "1")
                .retrieve()
                .body(String.class);
        assertThat(response).contains("https://github.com/test/repository");
    }

    /**
     * Регистрирует чат, добавляет ссылку, удаляет ссылку и проверяет, что список ссылок пуст.
     */
    @Test
    void addLinkAndDelete_listShouldBeEmpty() {
        RestClient scrapperClient = RestClient.builder()
                .baseUrl("http://localhost:" + scrapper.getMappedPort(8081))
                .build();
        scrapperClient.post().uri("/tg-chat/2").retrieve().toBodilessEntity();
        scrapperClient
                .post()
                .uri("/list")
                .header("Tg-Chat-Id", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repository2",
                      "tags": []
                    }
                    """)
                .retrieve()
                .toBodilessEntity();
        scrapperClient
                .method(org.springframework.http.HttpMethod.DELETE)
                .uri("/list")
                .header("Tg-Chat-Id", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repository2"
                    }
                    """)
                .retrieve()
                .toBodilessEntity();
        String response = scrapperClient
                .get()
                .uri("/list")
                .header("Tg-Chat-Id", "2")
                .retrieve()
                .body(String.class);
        assertThat(response).contains("\"size\":0");
    }
}
