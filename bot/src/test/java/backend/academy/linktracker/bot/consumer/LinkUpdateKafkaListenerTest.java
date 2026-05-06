package backend.academy.linktracker.bot.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.TestcontainersConfiguration;
import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.bot.service.telegram.CommandManager;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(
        properties = {
            "app.telegram.url=http://localhost:9999/bot",
            "app.clients.scrapper.base-url=http://localhost:8081",
            "spring.kafka.listener.auto-startup=true"
        })
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class LinkUpdateKafkaListenerTest {

    @MockitoBean
    CommandManager commandManager;

    @MockitoBean
    private MessageSender messageSender;

    @Autowired
    private KafkaTemplate<String, LinkUpdate> kafkaTemplate;

    /**
     * Ensures that a LinkUpdate sent to Kafka is consumed by the listener and passed to the MessageSender service.
     */
    @Test
    void shouldConsumeMessage() {
        LinkUpdate update = new LinkUpdate(1L, "https://github.com/test/repo", "description", List.of(1L));
        kafkaTemplate.send("link-updates", "1", update);
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> verify(messageSender)
                .send(eq(1L), eq("description")));
    }

    @Test
    void shouldSkipAlreadyProcessedMessage() {
        reset(messageSender);
        LinkUpdate update = new LinkUpdate(4L, "https://github.com/test/repo", "description", List.of(4L));
        ProducerRecord<String, LinkUpdate> firstRecord = recordWithEventId("4", update, "event-4");
        ProducerRecord<String, LinkUpdate> secondRecord = recordWithEventId("4", update, "event-4");
        kafkaTemplate.send(firstRecord);
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> verify(messageSender)
                .send(eq(4L), eq("description")));
        kafkaTemplate.send(secondRecord);
        Awaitility.await()
                .during(Duration.ofSeconds(2))
                .atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> verify(messageSender, times(1)).send(eq(4L), eq("description")));
    }

    @Test
    void shouldSendInvalidMessageToDlq() {
        LinkUpdate update = new LinkUpdate(2L, "https://github.com/test/repo", "description", List.of());
        kafkaTemplate.send("link-updates", "2", update);
        try (KafkaConsumer<String, LinkUpdate> consumer = dlqConsumer("validation-dlq-group")) {
            consumer.subscribe(List.of("link-updates.DLQ"));
            Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                ConsumerRecords<String, LinkUpdate> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records.count()).isGreaterThan(0);
                LinkUpdate received = records.iterator().next().value();
                assertThat(received.getId()).isEqualTo(2L);
            });
        }
    }

    @Test
    void shouldRetryProcessingErrorAndSendMessageToDlq() {
        reset(messageSender);
        doThrow(new RuntimeException("telegram is unavailable"))
                .when(messageSender)
                .send(eq(3L), eq("description"));
        LinkUpdate update = new LinkUpdate(3L, "https://github.com/test/repo", "description", List.of(3L));
        kafkaTemplate.send("link-updates", "3", update);
        try (KafkaConsumer<String, LinkUpdate> consumer = dlqConsumer("processing-dlq-group")) {
            consumer.subscribe(List.of("link-updates.DLQ"));
            Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                verify(messageSender, atLeast(3)).send(eq(3L), eq("description"));
                ConsumerRecords<String, LinkUpdate> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records.count()).isGreaterThan(0);
                LinkUpdate received = records.iterator().next().value();
                assertThat(received.getId()).isEqualTo(3L);
            });
        }
    }

    private KafkaConsumer<String, LinkUpdate> dlqConsumer(String groupId) {
        Object serversObj = kafkaTemplate
                .getProducerFactory()
                .getConfigurationProperties()
                .get(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG);
        String bootstrapServers = (serversObj instanceof List<?> list)
                ? String.join(",", list.stream().map(Object::toString).toList())
                : serversObj.toString();
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        return new KafkaConsumer<>(props, new StringDeserializer(), new JsonDeserializer<>(LinkUpdate.class));
    }

    private ProducerRecord<String, LinkUpdate> recordWithEventId(String key, LinkUpdate update, String eventId) {
        ProducerRecord<String, LinkUpdate> record = new ProducerRecord<>("link-updates", key, update);
        record.headers().add("event-id", eventId.getBytes(StandardCharsets.UTF_8));
        return record;
    }
}
