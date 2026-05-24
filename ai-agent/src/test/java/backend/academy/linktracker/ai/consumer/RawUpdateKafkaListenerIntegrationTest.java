package backend.academy.linktracker.ai.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.ai.TestcontainersConfiguration;
import backend.academy.linktracker.ai.dto.Priority;
import backend.academy.linktracker.ai.dto.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.dto.RawLinkUpdate;
import backend.academy.linktracker.ai.service.UpdateProcessingService;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest(
        properties = {
            "spring.kafka.listener.auto-startup=true",
            "ai-agent.kafka.raw-topic=ai-test.raw-updates",
            "ai-agent.kafka.processed-topic=ai-test.processed-updates",
            "ai-agent.kafka.dlq-topic=ai-test.raw-updates.DLQ",
            "ai-agent.kafka.partitions=1",
            "ai-agent.kafka.replicas=1",
            "ai-agent.filtering.stop-words[0]=spam",
            "ai-agent.filtering.excluded-authors[0]=bot-user",
            "ai-agent.filtering.min-length=10",
            "ai-agent.summarization.threshold=100",
            "ai-agent.summarization.mode=stub",
            "ai-agent.prioritization.high-keywords[0]=critical",
            "ai-agent.prioritization.high-keywords[1]=urgent",
            "ai-agent.prioritization.low-keywords[0]=typo",
            "ai-agent.prioritization.low-keywords[1]=docs",
            "ai-agent.grouping.window-ms=100"
        })
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@TestMethodOrder(OrderAnnotation.class)
class RawUpdateKafkaListenerIntegrationTest {
    private static final String RAW_TOPIC = "ai-test.raw-updates";
    private static final String PROCESSED_TOPIC = "ai-test.processed-updates";

    @Autowired
    private KafkaTemplate<String, RawLinkUpdate> rawKafkaTemplate;

    @Autowired
    private KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    @MockitoSpyBean
    private UpdateProcessingService processingService;

    @Test
    @Order(1)
    void skipsBadJson() throws Exception {
        waitForListenerAssignment();
        RawLinkUpdate validUpdate =
                new RawLinkUpdate(1L, "This update proves that listener is alive", "author", List.of(111L));
        Object serversObj = rawKafkaTemplate
                .getProducerFactory()
                .getConfigurationProperties()
                .get(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG);
        String bootstrapServers = (serversObj instanceof List<?> list)
                ? String.join(",", list.stream().map(Object::toString).toList())
                : serversObj.toString();
        Map<String, Object> consumerProperties = new HashMap<>();
        consumerProperties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        consumerProperties.put(ConsumerConfig.CLIENT_ID_CONFIG, "bad-json-test");
        consumerProperties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        consumerProperties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        Map<String, Object> producerProperties = new HashMap<>();
        producerProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        producerProperties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProperties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        TopicPartition processedPartition = new TopicPartition(PROCESSED_TOPIC, 0);
        try (KafkaConsumer<String, String> consumer =
                        new KafkaConsumer<>(consumerProperties, new StringDeserializer(), new StringDeserializer());
                KafkaProducer<String, String> producer = new KafkaProducer<>(producerProperties)) {
            consumer.assign(List.of(processedPartition));
            consumer.seekToBeginning(List.of(processedPartition));
            consumer.position(processedPartition);
            producer.send(new ProducerRecord<>(RAW_TOPIC, "bad", "{bad json")).get();
            rawKafkaTemplate.send(RAW_TOPIC, "1", validUpdate).join();
            Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records.records(PROCESSED_TOPIC))
                        .anySatisfy(record -> assertThat(record.value()).contains("\"id\":1"));
            });
        }
    }

    @Test
    @Order(2)
    void consumesValidMessage() {
        waitForListenerAssignment();
        RawLinkUpdate update =
                new RawLinkUpdate(2L, "This update should be processed by ai-agent", "author", List.of(222L));
        rawKafkaTemplate.send(RAW_TOPIC, "2", update).join();
        verify(processingService, timeout(10000))
                .process(argThat((RawLinkUpdate received) -> received != null && received.getId() == 2L));
    }

    @Test
    @Order(3)
    void publishesProcessedMessage() {
        waitForListenerAssignment();
        try (KafkaConsumer<String, ProcessedLinkUpdate> consumer = createConsumer("published-message")) {
            startReading(consumer, new TopicPartition(PROCESSED_TOPIC, 0));
            RawLinkUpdate update =
                    new RawLinkUpdate(3L, "critical update should be published", "author", List.of(333L));
            rawKafkaTemplate.send(RAW_TOPIC, "3", update).join();
            Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
                ConsumerRecords<String, ProcessedLinkUpdate> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records.records(PROCESSED_TOPIC))
                        .anySatisfy(record -> assertThat(record.value()).satisfies(received -> {
                            assertThat(received.id()).isEqualTo(3L);
                            assertThat(received.description()).isEqualTo("critical update should be published");
                            assertThat(received.tgChatIds()).containsExactly(333L);
                            assertThat(received.priority()).isEqualTo(Priority.HIGH);
                        }));
            });
        }
    }

    @Test
    @Order(4)
    void doesNotPublishFilteredMessage() {
        waitForListenerAssignment();
        try (KafkaConsumer<String, ProcessedLinkUpdate> consumer = createConsumer("filtered-message")) {
            startReading(consumer, new TopicPartition(PROCESSED_TOPIC, 0));
            RawLinkUpdate update = new RawLinkUpdate(4L, "spam update should be filtered", "author", List.of(444L));
            rawKafkaTemplate.send(RAW_TOPIC, "4", update).join();
            Awaitility.await()
                    .during(Duration.ofMillis(300))
                    .atMost(Duration.ofSeconds(2))
                    .untilAsserted(() -> {
                        ConsumerRecords<String, ProcessedLinkUpdate> records = consumer.poll(Duration.ofMillis(100));
                        assertThat(records.records(PROCESSED_TOPIC))
                                .noneSatisfy(record ->
                                        assertThat(record.value().id()).isEqualTo(4L));
                    });
        }
    }

    private void waitForListenerAssignment() {
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(
                        kafkaListenerEndpointRegistry.getListenerContainers().stream()
                                .flatMap(container -> container.getAssignedPartitions().stream()))
                .isNotEmpty());
    }

    private KafkaConsumer<String, ProcessedLinkUpdate> createConsumer(String name) {
        Object serversProperty = rawKafkaTemplate
                .getProducerFactory()
                .getConfigurationProperties()
                .get(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG);
        String bootstrapServers = (serversProperty instanceof List<?> list)
                ? String.join(",", list.stream().map(Object::toString).toList())
                : serversProperty.toString();
        Map<String, Object> consumerProperties = new HashMap<>();
        consumerProperties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        consumerProperties.put(ConsumerConfig.GROUP_ID_CONFIG, name + "-" + UUID.randomUUID());
        consumerProperties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        consumerProperties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        consumerProperties.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        return new KafkaConsumer<>(
                consumerProperties, new StringDeserializer(), new JsonDeserializer<>(ProcessedLinkUpdate.class, false));
    }

    private void startReading(KafkaConsumer<String, ProcessedLinkUpdate> consumer, TopicPartition partition) {
        consumer.assign(List.of(partition));
        consumer.seekToEnd(List.of(partition));
        consumer.position(partition);
    }
}
