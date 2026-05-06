package backend.academy.linktracker.scrapper.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OutboxEvent(
        UUID id,
        String eventType,
        Long aggregateId,
        String payload,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime sentAt) {}
