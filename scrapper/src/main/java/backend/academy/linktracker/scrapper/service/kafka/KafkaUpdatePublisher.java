package backend.academy.linktracker.scrapper.service.kafka;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.configuration.properties.KafkaProperties;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class KafkaUpdatePublisher {
    private final ObjectProvider<KafkaTemplate<String, LinkUpdate>> kafkaTemplate;
    private final KafkaProperties kafkaProperties;
    private final ObjectProvider<KafkaTemplate<String, Object>> avroKafkaTemplate;

    @Value("${app.kafka.use-avro:false}")
    private boolean useAvro;

    public KafkaUpdatePublisher(
            ObjectProvider<KafkaTemplate<String, LinkUpdate>> kafkaTemplate,
            KafkaProperties kafkaProperties,
            @Qualifier("avroKafkaTemplate") ObjectProvider<KafkaTemplate<String, Object>> avroKafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaProperties = kafkaProperties;
        this.avroKafkaTemplate = avroKafkaTemplate;
    }

    public CompletableFuture<? extends SendResult<String, ?>> publish(LinkUpdate update) {
        return publish(update, null);
    }

    public CompletableFuture<? extends SendResult<String, ?>> publish(LinkUpdate update, String eventId) {
        String key = update.id() == null ? null : update.id().toString();
        if (useAvro) {
            var event = backend.academy.linktracker.kafka.avro.LinkUpdateEvent.newBuilder()
                    .setId(update.id())
                    .setUrl(update.url().toString())
                    .setDescription(update.description())
                    .setTgChatIds(update.tgChatIds())
                    .build();
            ProducerRecord<String, Object> record = new ProducerRecord<>(kafkaProperties.avroTopic(), key, event);
            addEventIdHeader(record, eventId);
            return avroKafkaTemplate.getObject().send(record);
        }
        ProducerRecord<String, LinkUpdate> record = new ProducerRecord<>(kafkaProperties.topic(), key, update);
        addEventIdHeader(record, eventId);
        return kafkaTemplate.getObject().send(record);
    }

    private void addEventIdHeader(ProducerRecord<?, ?> record, String eventId) {
        if (eventId != null) {
            record.headers().add("event-id", eventId.getBytes(StandardCharsets.UTF_8));
        }
    }
}
