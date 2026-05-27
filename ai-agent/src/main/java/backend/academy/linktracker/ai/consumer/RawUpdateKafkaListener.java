package backend.academy.linktracker.ai.consumer;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.dto.RawLinkUpdate;
import backend.academy.linktracker.ai.service.UpdateProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RawUpdateKafkaListener {
    private static final String EVENT_ID = "event-id";

    private final UpdateProcessingService processingService;
    private final KafkaTemplate<String, ProcessedLinkUpdate> kafkaTemplate;
    private final AiAgentProperties properties;

    @KafkaListener(topics = "${ai-agent.kafka.raw-topic}", containerFactory = "rawUpdateKafkaListenerContainerFactory")
    public void handle(RawLinkUpdate update, @Header(name = EVENT_ID, required = false) byte[] eventIdHeader) {
        if (update == null) {
            log.warn("Skipped kafka message as it could not be deserialized");
            return;
        }
        log.atInfo()
                .addKeyValue("link_id", update.getId())
                .addKeyValue("author", update.getAuthor())
                .log("Raw Kafka update received");
        processingService
                .process(update)
                .ifPresentOrElse(processedUpdate -> publish(processedUpdate, eventIdHeader), () -> log.atInfo()
                        .addKeyValue("link_id", update.getId())
                        .log("Filtered raw Kafka update"));
    }

    private void publish(ProcessedLinkUpdate update, byte[] eventIdHeader) {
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
