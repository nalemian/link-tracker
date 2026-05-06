package backend.academy.linktracker.bot.consumer;

import backend.academy.linktracker.bot.client.exception.ProcessingException;
import backend.academy.linktracker.bot.client.exception.ValidationException;
import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.kafka.avro.LinkUpdateEvent;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.kafka.use-avro", havingValue = "true")
public class AvroLinkUpdateKafkaListener {
    private final MessageSender messageSender;
    private final ProcessedEventRepository processedEventRepository;

    @KafkaListener(topics = "${app.kafka.avro-topic}", containerFactory = "avroKafkaListenerContainerFactory")
    public void handle(LinkUpdateEvent event, @Header(name = "event-id", required = false) byte[] eventIdHeader) {
        if (event == null
                || event.getTgChatIds() == null
                || event.getTgChatIds().isEmpty()) {
            throw new ValidationException("Invalid Avro message");
        }
        String eventId = eventId(eventIdHeader);
        if (eventId != null && processedEventRepository.isProcessed(eventId)) {
            log.atInfo()
                    .addKeyValue("event_id", eventId)
                    .addKeyValue("link_id", event.getId())
                    .log("Avro Kafka message was already processed");
            return;
        }
        log.atInfo()
                .addKeyValue("link_id", event.getId())
                .addKeyValue("chat_ids", event.getTgChatIds())
                .log("Avro Kafka message received");
        try {
            for (Long chatId : event.getTgChatIds()) {
                messageSender.send(chatId, event.getDescription().toString());
            }
            if (eventId != null) {
                processedEventRepository.markProcessed(eventId);
            }
        } catch (Exception e) {
            throw new ProcessingException("Failed to process Avro message", e);
        }
    }

    private String eventId(byte[] header) {
        return header == null ? null : new String(header, StandardCharsets.UTF_8);
    }
}
