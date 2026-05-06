package backend.academy.linktracker.scrapper.service.outbox;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.configuration.properties.KafkaProperties;
import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.repository.OutboxEventRepository;
import backend.academy.linktracker.scrapper.service.kafka.KafkaUpdatePublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnExpression("'${app.message-transport:kafka}' == 'kafka' and '${app.kafka.outbox.enabled:true}' == 'true'")
public class OutboxPublisherService {
    private final OutboxEventRepository outboxEventRepository;
    private final KafkaUpdatePublisher kafkaUpdatePublisher;
    private final KafkaProperties kafkaProperties;
    private final ObjectMapper objectMapper;

    @Transactional
    public int publishPendingBatch() {
        List<OutboxEvent> events = outboxEventRepository.findPendingForUpdate(
                kafkaProperties.outbox().batchSize());
        for (OutboxEvent event : events) {
            publish(event);
        }
        return events.size();
    }

    private void publish(OutboxEvent event) {
        try {
            LinkUpdate update = objectMapper.readValue(event.payload(), LinkUpdate.class);
            var result = kafkaUpdatePublisher
                    .publish(update, event.id().toString())
                    .get(kafkaProperties.outbox().publishTimeoutMs(), TimeUnit.MILLISECONDS);
            outboxEventRepository.markSent(event.id());
            log.atInfo()
                    .addKeyValue("outbox_id", event.id())
                    .addKeyValue("topic", result.getRecordMetadata().topic())
                    .addKeyValue("partition", result.getRecordMetadata().partition())
                    .addKeyValue("offset", result.getRecordMetadata().offset())
                    .log("Outbox event published");
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Outbox event payload is invalid: " + event.id(), e);
        } catch (Exception e) {
            log.atWarn()
                    .addKeyValue("outbox_id", event.id())
                    .addKeyValue("error", e.getMessage())
                    .log("Outbox event was not published and remains pending");
        }
    }
}
