package backend.academy.linktracker.bot.consumer;

import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import backend.academy.linktracker.bot.client.exception.ProcessingException;
import backend.academy.linktracker.bot.client.exception.ValidationException;
import backend.academy.linktracker.bot.service.MessageSender;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LinkUpdateKafkaListener {
    private final MessageSender messageSender;
    private final ProcessedEventRepository processedEventRepository;

    @KafkaListener(topics = "${app.kafka.topic}", containerFactory = "kafkaListenerContainerFactory")
    public void handle(LinkUpdate update, @Header(name = "event-id", required = false) byte[] eventIdHeader) {
        if (update == null) {
            throw new ValidationException("Message is null");
        }
        if (update.getTgChatIds() == null || update.getTgChatIds().isEmpty()) {
            throw new ValidationException("Invalid chat ids");
        }
        String eventId = eventId(eventIdHeader);
        if (eventId != null && processedEventRepository.isProcessed(eventId)) {
            log.atInfo()
                    .addKeyValue("event_id", eventId)
                    .addKeyValue("link_id", update.getId())
                    .log("Kafka message was already processed");
            return;
        }
        log.atInfo()
                .addKeyValue("link_id", update.getId())
                .addKeyValue("chat_ids", update.getTgChatIds())
                .log("Kafka message received");

        try {
            for (Long chatId : update.getTgChatIds()) {
                messageSender.send(chatId, update.getDescription());
            }
            if (eventId != null) {
                processedEventRepository.markProcessed(eventId);
            }
        } catch (Exception e) {
            throw new ProcessingException("Failed to process message", e);
        }
    }

    private String eventId(byte[] header) {
        return header == null ? null : new String(header, StandardCharsets.UTF_8);
    }
}
