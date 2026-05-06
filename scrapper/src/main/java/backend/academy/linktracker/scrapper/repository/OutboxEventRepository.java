package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.OutboxEvent;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository {
    void save(OutboxEvent event);

    List<OutboxEvent> findPendingForUpdate(int limit);

    void markSent(UUID id);
}
