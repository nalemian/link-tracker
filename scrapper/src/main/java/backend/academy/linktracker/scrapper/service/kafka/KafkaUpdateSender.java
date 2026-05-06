package backend.academy.linktracker.scrapper.service.kafka;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import java.util.concurrent.CompletionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@ConditionalOnExpression(
        "'${app.message-transport:kafka}' == 'kafka' and '${app.kafka.outbox.enabled:true}' == 'false'")
public class KafkaUpdateSender implements UpdateSender {
    private final KafkaUpdatePublisher publisher;

    public KafkaUpdateSender(KafkaUpdatePublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void send(LinkUpdate update) {
        try {
            publisher
                    .publish(update)
                    .whenComplete((result, exception) -> {
                        if (exception == null) {
                            log.atInfo()
                                    .addKeyValue(
                                            "topic", result.getRecordMetadata().topic())
                                    .addKeyValue(
                                            "partition",
                                            result.getRecordMetadata().partition())
                                    .addKeyValue(
                                            "offset", result.getRecordMetadata().offset())
                                    .addKeyValue("link_id", update.id())
                                    .log("Kafka message delivered successfully");
                        }
                    })
                    .join();
        } catch (CompletionException exception) {
            log.atError()
                    .addKeyValue("link_id", update.id())
                    .addKeyValue("error", exception.getMessage())
                    .log("Kafka message delivery failed");

            throw new RuntimeException("Failed to send update to Kafka", exception);
        }
    }
}
