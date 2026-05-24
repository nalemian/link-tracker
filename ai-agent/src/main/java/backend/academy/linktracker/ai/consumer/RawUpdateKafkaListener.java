package backend.academy.linktracker.ai.consumer;

import backend.academy.linktracker.ai.dto.RawLinkUpdate;
import backend.academy.linktracker.ai.service.UpdateGroupingService;
import backend.academy.linktracker.ai.service.UpdateProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RawUpdateKafkaListener {
    private static final String EVENT_ID = "event-id";

    private final UpdateProcessingService processingService;
    private final UpdateGroupingService groupingService;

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
                .ifPresentOrElse(
                        processedUpdate -> groupingService.submit(processedUpdate, eventIdHeader), () -> log.atInfo()
                                .addKeyValue("link_id", update.getId())
                                .log("Filtered raw Kafka update"));
    }
}
