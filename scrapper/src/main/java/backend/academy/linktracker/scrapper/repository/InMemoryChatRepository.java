package backend.academy.linktracker.scrapper.repository;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * In-memory реализация репозитория чатов.
 */
@Repository
public class InMemoryChatRepository implements ChatRepository {

    private final Set<Long> chats = ConcurrentHashMap.newKeySet();

    @Override
    public boolean exists(Long chatId) {
        return chats.contains(chatId);
    }

    @Override
    public void add(Long chatId) {
        chats.add(chatId);
    }

    @Override
    public void remove(Long chatId) {
        chats.remove(chatId);
    }
}
