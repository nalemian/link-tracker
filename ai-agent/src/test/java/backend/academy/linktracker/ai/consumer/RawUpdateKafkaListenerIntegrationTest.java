package backend.academy.linktracker.ai.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.ai.TestcontainersConfiguration;
import backend.academy.linktracker.ai.dto.RawLinkUpdate;
import backend.academy.linktracker.ai.service.UpdateProcessingService;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
            "ai-agent.summarization.threshold=30",
            "ai-agent.summarization.mode=stub"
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
        Map<String, Object> consumerProps = new HashMap<>();
        consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        consumerProps.put(ConsumerConfig.CLIENT_ID_CONFIG, "bad-json-test");
        consumerProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        Map<String, Object> producerProps = new HashMap<>();
        producerProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        TopicPartition processedPartition = new TopicPartition(PROCESSED_TOPIC, 0);
        try (KafkaConsumer<String, String> consumer =
                        new KafkaConsumer<>(consumerProps, new StringDeserializer(), new StringDeserializer());
                KafkaProducer<String, String> producer = new KafkaProducer<>(producerProps)) {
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

    private void waitForListenerAssignment() {
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(
                        kafkaListenerEndpointRegistry.getListenerContainers().stream()
                                .flatMap(container -> container.getAssignedPartitions().stream()))
                .isNotEmpty());
    }
}
