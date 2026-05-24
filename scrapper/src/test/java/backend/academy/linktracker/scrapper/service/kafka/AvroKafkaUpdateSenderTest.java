package backend.academy.linktracker.scrapper.service.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.kafka.avro.LinkUpdateEvent;
import backend.academy.linktracker.scrapper.IntegrationTestContainers;
import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroDeserializerConfig;
import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(
        properties = {
            "app.kafka.use-avro=true",
            "app.kafka.outbox.enabled=false",
            "app.kafka.schema-registry-url=mock://scrapper-avro-sender-test"
        })
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AvroKafkaUpdateSenderTest extends IntegrationTestContainers {

    @Autowired
    private UpdateSender updateSender;

    @Autowired
    private KafkaTemplate<String, Object> avroKafkaTemplate;

    @Test
    void shouldSendAvroMessageToKafka() {
        LinkUpdate update = new LinkUpdate(1L, URI.create("https://github.com"), "updated", List.of(123L));
        updateSender.send(update);
        Object serversObj = avroKafkaTemplate
                .getProducerFactory()
                .getConfigurationProperties()
                .get(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG);
        String bootstrapServers = (serversObj instanceof List<?> list)
                ? String.join(",", list.stream().map(Object::toString).toList())
                : serversObj.toString();
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "avro-test-group");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaAvroDeserializer.class);
        props.put("schema.registry.url", "mock://scrapper-avro-sender-test");
        props.put(KafkaAvroDeserializerConfig.SPECIFIC_AVRO_READER_CONFIG, true);
        KafkaConsumer<String, Object> consumer = new KafkaConsumer<>(props);
        consumer.subscribe(List.of("link-updates-avro"));
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            ConsumerRecords<String, Object> records = consumer.poll(Duration.ofMillis(500));
            assertThat(records.count()).isGreaterThan(0);
            LinkUpdateEvent received =
                    (LinkUpdateEvent) records.iterator().next().value();
            assertThat(received.getId()).isEqualTo(1L);
            assertThat(received.getDescription().toString()).isEqualTo("updated");
            assertThat(received.getTgChatIds()).containsExactly(123L);
        });
        consumer.close();
    }
}
