package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.configuration.properties.KafkaProperties;
import backend.academy.linktracker.scrapper.repository.OutboxEventRepository;
import backend.academy.linktracker.scrapper.service.http.HttpUpdateSender;
import backend.academy.linktracker.scrapper.service.kafka.KafkaUpdatePublisher;
import backend.academy.linktracker.scrapper.service.kafka.KafkaUpdateSender;
import backend.academy.linktracker.scrapper.service.outbox.OutboxUpdateSender;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.core.KafkaTemplate;

class UpdateSenderSelectionTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    HttpUpdateSender.class,
                    KafkaUpdateSender.class,
                    KafkaUpdatePublisher.class,
                    OutboxUpdateSender.class)
            .withBean(BotClient.class, () -> mock(BotClient.class))
            .withBean(OutboxEventRepository.class, () -> mock(OutboxEventRepository.class))
            .withBean(ObjectMapper.class, ObjectMapper::new)
            .withBean(
                    KafkaProperties.class,
                    () -> new KafkaProperties(
                            "link-updates",
                            "link-updates-avro",
                            1,
                            (short) 1,
                            false,
                            "mock://sender-selection-test",
                            new KafkaProperties.Outbox(true, 10, 5000)))
            .withBean(KafkaTemplate.class, () -> mock(KafkaTemplate.class));

    @Test
    void shouldUseHttpSenderWhenHttpConfigured() {
        contextRunner.withPropertyValues("app.message-transport=http").run(context -> {
            assertThat(context).hasSingleBean(UpdateSender.class);
            assertThat(context.getBean(UpdateSender.class)).isInstanceOf(HttpUpdateSender.class);
        });
    }

    @Test
    void shouldUseOutboxSenderWhenKafkaConfigured() {
        contextRunner.withPropertyValues("app.message-transport=kafka").run(context -> {
            assertThat(context).hasSingleBean(UpdateSender.class);
            assertThat(context.getBean(UpdateSender.class)).isInstanceOf(OutboxUpdateSender.class);
        });
    }

    @Test
    void shouldUseDirectKafkaSenderWhenOutboxDisabled() {
        contextRunner
                .withPropertyValues("app.message-transport=kafka", "app.kafka.outbox.enabled=false")
                .run(context -> {
                    assertThat(context).hasSingleBean(UpdateSender.class);
                    assertThat(context.getBean(UpdateSender.class)).isInstanceOf(KafkaUpdateSender.class);
                });
    }
}
