package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.LinkEntity;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * In-memory реализация репозитория ссылок.
 */
@Repository
public class InMemoryLinkRepository implements LinkRepository {

    private final Map<Long, Map<URI, LinkEntity>> storage = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(1);

    @Override
    public boolean isTracked(Long chatId, URI link) {
        return storage.getOrDefault(chatId, Map.of()).containsKey(link);
    }

    @Override
    public LinkEntity save(Long chatId, URI link, List<String> tags, List<String> filters) {
        Long id = idSequence.getAndIncrement();
        LinkEntity linkEntity = new LinkEntity(id, link, tags, filters);
        storage.computeIfAbsent(chatId, idKey -> new ConcurrentHashMap<>()).put(link, linkEntity);
        return linkEntity;
    }

    @Override
    public LinkEntity remove(Long chatId, URI link) {
        Map<URI, LinkEntity> links = storage.get(chatId);
        if (links == null) return null;
        return links.remove(link);
    }

    @Override
    public List<LinkEntity> findAll(Long chatId) {
        return new ArrayList<>(storage.getOrDefault(chatId, Map.of()).values());
    }

    @Override
    public void removeAll(Long chatId) {
        storage.remove(chatId);
    }
}
