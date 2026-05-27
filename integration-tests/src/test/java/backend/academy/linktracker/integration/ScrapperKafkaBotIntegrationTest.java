package backend.academy.linktracker.integration;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.BotApplication;
import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.scrapper.ScrapperApplication;
import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.service.kafka.KafkaUpdatePublisher;
import com.pengrad.telegrambot.TelegramBot;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.MapPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
class ScrapperKafkaBotIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("scrapper")
            .withUsername("postgres")
            .withPassword("postgres");

    @Container
    static final ConfluentKafkaContainer kafka =
            new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.4.0"));

    @Test
    void shouldDeliverUpdateFromScrapperToBot() throws Exception {
        try (ConfigurableApplicationContext scrapperContext = scrapperContext();
                ConfigurableApplicationContext botContext = botContext()) {
            KafkaUpdatePublisher updatePublisher = scrapperContext.getBean(KafkaUpdatePublisher.class);
            MessageSender messageSender = botContext.getBean(MessageSender.class);
            LinkUpdate update =
                    new LinkUpdate(42L, URI.create("https://github.com/test/repo"), "repo updated", List.of(123L));
            updatePublisher.publish(update).get(5, TimeUnit.SECONDS);
            Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> verify(messageSender)
                    .send(eq(123L), eq("repo updated")));
        }
    }

    private ConfigurableApplicationContext scrapperContext() {
        return new SpringApplicationBuilder(ScrapperApplication.class)
                .initializers(context -> {
                    context.getBeanFactory().registerSingleton("kafkaConnectionDetails", (KafkaConnectionDetails)
                            () -> List.of(kafka.getBootstrapServers()));
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new MapPropertySource(
                                    "e2e-scrapper",
                                    Map.ofEntries(
                                            Map.entry("spring.profiles.active", "test"),
                                            Map.entry("spring.application.name", "scrapper"),
                                            Map.entry("server.port", "0"),
                                            Map.entry("spring.datasource.url", postgres.getJdbcUrl()),
                                            Map.entry("spring.datasource.username", postgres.getUsername()),
                                            Map.entry("spring.datasource.password", postgres.getPassword()),
                                            Map.entry("spring.liquibase.enabled", "true"),
                                            Map.entry(
                                                    "spring.liquibase.change-log", "classpath:db/changelog/master.xml"),
                                            Map.entry("spring.kafka.bootstrap-servers", kafka.getBootstrapServers()),
                                            Map.entry("spring.task.scheduling.enabled", "false"),
                                            Map.entry("app.access-type", "SQL"),
                                            Map.entry("app.github.token", "test-token"),
                                            Map.entry("app.stackoverflow.key", "test-key"),
                                            Map.entry("app.stackoverflow.access-token", "test-token"),
                                            Map.entry("app.scheduler.interval-ms", "30000"),
                                            Map.entry("app.scheduler.batch-size", "100"),
                                            Map.entry("app.scheduler.threads", "1"),
                                            Map.entry("app.message-transport", "kafka"),
                                            Map.entry("app.kafka.topic", "link-updates"),
                                            Map.entry("app.kafka.avro-topic", "link-updates-avro"),
                                            Map.entry("app.kafka.partitions", "1"),
                                            Map.entry("app.kafka.replicas", "1"),
                                            Map.entry("app.kafka.use-avro", "false"),
                                            Map.entry("app.kafka.outbox.enabled", "true"),
                                            Map.entry("app.valkey.cache.enabled", "false"),
                                            Map.entry("app.valkey.cache.ttl", "2s"),
                                            Map.entry("app.valkey.cache.client-side.enabled", "false"),
                                            Map.entry("app.valkey.cache.client-side.max-size", "100"))));
                })
                .run();
    }

    private ConfigurableApplicationContext botContext() {
        return new SpringApplicationBuilder(BotApplication.class, BotTestConfiguration.class)
                .properties("spring.main.allow-bean-definition-overriding=true")
                .initializers(context -> {
                    context.getBeanFactory().registerSingleton("kafkaConnectionDetails", (KafkaConnectionDetails)
                            () -> List.of(kafka.getBootstrapServers()));
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(new MapPropertySource(
                                    "e2e-bot",
                                    Map.ofEntries(
                                            Map.entry("spring.profiles.active", "test"),
                                            Map.entry("spring.main.allow-bean-definition-overriding", "true"),
                                            Map.entry(
                                                    "spring.autoconfigure.exclude",
                                                    String.join(
                                                            ",",
                                                            DataSourceAutoConfiguration.class.getName(),
                                                            HibernateJpaAutoConfiguration.class.getName(),
                                                            LiquibaseAutoConfiguration.class.getName())),
                                            Map.entry("server.port", "0"),
                                            Map.entry("spring.kafka.bootstrap-servers", kafka.getBootstrapServers()),
                                            Map.entry("spring.kafka.consumer.group-id", "e2e-bot-group"),
                                            Map.entry("spring.kafka.listener.auto-startup", "true"),
                                            Map.entry("app.telegram.url", "http://localhost:9999/bot"),
                                            Map.entry("app.telegram.token", "test-token"),
                                            Map.entry("app.clients.scrapper.base-url", "http://localhost:8081"),
                                            Map.entry("app.kafka.topic", "link-updates"),
                                            Map.entry("app.kafka.use-avro", "false"),
                                            Map.entry("app.kafka.retry.attempts", "1"),
                                            Map.entry("app.kafka.retry.delay-ms", "0"))));
                })
                .run();
    }

    @Configuration(proxyBeanMethods = false)
    static class BotTestConfiguration {
        @Bean
        @Primary
        MessageSender messageSender() {
            return mock(MessageSender.class);
        }

        @Bean
        @Primary
        TelegramBot telegramBot() {
            return mock(TelegramBot.class);
        }
    }
}
