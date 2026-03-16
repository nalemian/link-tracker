package backend.academy.linktracker.scrapper;

import java.time.Duration;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.PullPolicy;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Поднимает контейнеры Bot и Scrapper.
 */
@Testcontainers
public abstract class TestContainers {
    protected static Network network = Network.newNetwork();

    @Container
    protected static GenericContainer<?> scrapper = new GenericContainer<>("linktracker-scrapper:latest")
            .withImagePullPolicy(PullPolicy.defaultPolicy())
            .withNetwork(network)
            .withNetworkAliases("scrapper")
            .withEnv("SERVER_PORT", "8081")
            .withEnv("APP_CLIENTS_BOT_BASE_URL", "http://bot:8080")
            .withExposedPorts(8081)
            .waitingFor(Wait.forHttp("/actuator/health").forPort(8081).withStartupTimeout(Duration.ofSeconds(60)));

    @Container
    protected static GenericContainer<?> bot = new GenericContainer<>("linktracker-bot:latest")
            .withImagePullPolicy(PullPolicy.defaultPolicy())
            .withNetwork(network)
            .withNetworkAliases("bot")
            .withEnv("SERVER_PORT", "8080")
            .withEnv("APP_CLIENTS_SCRAPPER_BASE_URL", "http://scrapper:8081")
            .withEnv("APP_TELEGRAM_TOKEN", "test-token")
            .withExposedPorts(8080)
            .waitingFor(Wait.forHttp("/actuator/health").forPort(8080).withStartupTimeout(Duration.ofSeconds(60)));
}
