package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.model.OutboxEvent;
import backend.academy.linktracker.scrapper.repository.OutboxEventRepository;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SqlOutboxEventRepository implements OutboxEventRepository {
    private static final String PENDING = "PENDING";
    private static final String SENT = "SENT";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void save(OutboxEvent event) {
        jdbcTemplate.update(
                """
                    INSERT INTO outbox_events(id, event_type, aggregate_id, payload, status, created_at)
                    VALUES (?, ?, ?, ?::jsonb, ?, ?)
                """,
                event.id(),
                event.eventType(),
                event.aggregateId(),
                event.payload(),
                PENDING,
                Timestamp.from(event.createdAt().toInstant()));
    }

    @Override
    public List<OutboxEvent> findPendingForUpdate(int limit) {
        return jdbcTemplate.query(
                """
                    SELECT id, event_type, aggregate_id, payload::text AS payload, status, created_at, sent_at
                    FROM outbox_events
                    WHERE status = ?
                    ORDER BY created_at, id
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                """,
                (resultSet, rowNum) -> new OutboxEvent(
                        resultSet.getObject("id", UUID.class),
                        resultSet.getString("event_type"),
                        resultSet.getObject("aggregate_id", Long.class),
                        resultSet.getString("payload"),
                        resultSet.getString("status"),
                        toOffsetDateTime(resultSet.getTimestamp("created_at")),
                        toOffsetDateTime(resultSet.getTimestamp("sent_at"))),
                PENDING,
                limit);
    }

    @Override
    public void markSent(UUID id) {
        jdbcTemplate.update("""
                    UPDATE outbox_events
                    SET status = ?, sent_at = NOW()
                    WHERE id = ?
                """, SENT, id);
    }

    private OffsetDateTime toOffsetDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }
}
