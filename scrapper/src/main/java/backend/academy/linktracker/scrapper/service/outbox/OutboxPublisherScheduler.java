package backend.academy.linktracker.scrapper.service.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnExpression("'${app.message-transport:kafka}' == 'kafka' and '${app.kafka.outbox.enabled:true}' == 'true'")
@ConditionalOnProperty(value = "spring.task.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPublisherScheduler {
    private final OutboxPublisherService outboxPublisherService;

    @Scheduled(fixedDelayString = "${app.kafka.outbox.poll-interval-ms:1000}")
    public void publishPending() {
        int processed = outboxPublisherService.publishPendingBatch();
        if (processed > 0) {
            log.atInfo().addKeyValue("events_count", processed).log("Outbox publisher batch finished");
        }
    }
}
