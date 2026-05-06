package backend.academy.linktracker.bot.consumer;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class InMemoryProcessedEventRepository implements ProcessedEventRepository {
    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();

    @Override
    public boolean isProcessed(String eventId) {
        return processedEventIds.contains(eventId);
    }

    @Override
    public void markProcessed(String eventId) {
        processedEventIds.add(eventId);
    }
}
