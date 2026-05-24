package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.ProcessedLinkUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaProcessedUpdatePublisher implements ProcessedUpdatePublisher {
    private static final String EVENT_ID = "event-id";

    private final KafkaTemplate<String, ProcessedLinkUpdate> kafkaTemplate;
    private final AiAgentProperties properties;

    @Override
    public void publish(ProcessedLinkUpdate update, byte[] eventIdHeader) {
        String key = update.id() == null ? null : update.id().toString();
        ProducerRecord<String, ProcessedLinkUpdate> record =
                new ProducerRecord<>(properties.kafka().processedTopic(), key, update);
        if (eventIdHeader != null) {
            record.headers().add(EVENT_ID, eventIdHeader);
        }
        kafkaTemplate.send(record).whenComplete((result, exception) -> {
            if (exception == null) {
                log.atInfo()
                        .addKeyValue("link_id", update.id())
                        .addKeyValue("topic", result.getRecordMetadata().topic())
                        .log("Published processed Kafka update");
            } else {
                log.atError()
                        .addKeyValue("link_id", update.id())
                        .addKeyValue("error", exception.getMessage())
                        .log("Failed to publish processed Kafka update");
            }
        });
    }
}
