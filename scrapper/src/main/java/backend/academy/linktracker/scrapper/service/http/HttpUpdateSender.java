package backend.academy.linktracker.scrapper.service.http;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import backend.academy.linktracker.scrapper.service.kafka.KafkaUpdatePublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * HTTP-реализация отправки уведомлений scrapper → bot
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.message-transport", havingValue = "http")
public class HttpUpdateSender implements UpdateSender {
    private final BotClient botClient;
    private final KafkaUpdatePublisher kafkaUpdatePublisher;

    @Override
    public void send(LinkUpdate update) {
        try {
            botClient.sendUpdate(update);
        } catch (RuntimeException exception) {
            log.atWarn()
                    .addKeyValue("link_id", update.id())
                    .addKeyValue("exception", exception.getClass().getSimpleName())
                    .log("HTTP update delivery failed, falling back to Kafka");
            sendWithKafkaFallback(update, exception);
        }
    }

    private void sendWithKafkaFallback(LinkUpdate update, RuntimeException httpException) {
        try {
            kafkaUpdatePublisher.publish(update).join();
            log.atInfo().addKeyValue("link_id", update.id()).log("Kafka fallback delivered link update");
        } catch (RuntimeException exception) {
            httpException.addSuppressed(exception);
            log.atError()
                    .addKeyValue("link_id", update.id())
                    .addKeyValue("exception", exception.getClass().getSimpleName())
                    .log("Kafka fallback delivery failed");
            throw httpException;
        }
    }
}
