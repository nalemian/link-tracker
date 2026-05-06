package backend.academy.linktracker.scrapper.service.outbox;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.repository.OutboxEventRepository;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression("'${app.message-transport:kafka}' == 'kafka' and '${app.kafka.outbox.enabled:true}' == 'true'")
public class OutboxUpdateSender implements UpdateSender {
    private static final String EVENT_TYPE = "LinkUpdate";
    private static final String PENDING = "PENDING";

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void send(LinkUpdate update) {
        try {
            outboxEventRepository.save(new OutboxEvent(
                    UUID.randomUUID(),
                    EVENT_TYPE,
                    update.id(),
                    objectMapper.writeValueAsString(update),
                    PENDING,
                    OffsetDateTime.now(),
                    null));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize link update for outbox", e);
        }
    }
}
