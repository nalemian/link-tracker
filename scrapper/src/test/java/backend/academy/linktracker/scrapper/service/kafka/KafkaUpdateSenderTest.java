package backend.academy.linktracker.scrapper.service.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.IntegrationTestContainers;
import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.service.UpdateSender;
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
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "app.kafka.outbox.enabled=false")
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class KafkaUpdateSenderTest extends IntegrationTestContainers {

    @Autowired
    private UpdateSender updateSender;

    @Autowired
    private KafkaTemplate<String, LinkUpdate> kafkaTemplate;

    @Test
    void shouldSendMessageToKafka() {
        LinkUpdate update = new LinkUpdate(1L, URI.create("https://github.com"), "updated", List.of(123L));

        updateSender.send(update);
        Object serversObj = kafkaTemplate
                .getProducerFactory()
                .getConfigurationProperties()
                .get(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG);
        String bootstrapServers = (serversObj instanceof List<?> list)
                ? String.join(",", list.stream().map(Object::toString).toList())
                : serversObj.toString();
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        KafkaConsumer<String, LinkUpdate> consumer =
                new KafkaConsumer<>(props, new StringDeserializer(), new JsonDeserializer<>(LinkUpdate.class));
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
    }
}
