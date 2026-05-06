package backend.academy.linktracker.scrapper.service.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
class KafkaIntegrationTest {

    @Container
    static ConfluentKafkaContainer kafka =
            new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.4.0"));

    @Test
    void shouldSendAndReceiveMessageViaKafka() {
        String bootstrapServers = kafka.getHost() + ":" + kafka.getMappedPort(9092);
        Producer<String, LinkUpdate> producer = new KafkaProducer<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class));
        LinkUpdate update = new LinkUpdate(1L, URI.create("https://github.com"), "updated", List.of(123L));
        producer.send(new ProducerRecord<>("link-updates", "1", update));
        producer.flush();
        KafkaConsumer<String, LinkUpdate> consumer = new KafkaConsumer<>(
                Map.of(
                        ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                        ConsumerConfig.GROUP_ID_CONFIG, "test-group",
                        ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                        JsonDeserializer.TRUSTED_PACKAGES, "*"),
                new StringDeserializer(),
                new JsonDeserializer<>(LinkUpdate.class));
        consumer.subscribe(List.of("link-updates"));
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            ConsumerRecords<String, LinkUpdate> records = consumer.poll(Duration.ofMillis(500));
            assertThat(records.count()).isGreaterThan(0);
            LinkUpdate received = records.iterator().next().value();
            assertThat(received.id()).isEqualTo(1L);
            assertThat(received.description()).isEqualTo("updated");
            assertThat(received.tgChatIds()).containsExactly(123L);
        });
        consumer.close();
        producer.close();
    }
}
