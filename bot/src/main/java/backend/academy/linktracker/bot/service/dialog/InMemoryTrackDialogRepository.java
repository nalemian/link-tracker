package backend.academy.linktracker.bot.service.dialog;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * In-memory реализация хранилища состояний диалога.
 */
@Repository
public class InMemoryTrackDialogRepository implements TrackDialogRepository {

    private final Map<Long, TrackDialogState> sessions = new ConcurrentHashMap<>();

    @Override
    public TrackDialogState find(Long chatId) {
        return sessions.get(chatId);
    }

    @Override
    public void save(TrackDialogState session) {
        sessions.put(session.chatId(), session);
    }

    @Override
    public void remove(Long chatId) {
        sessions.remove(chatId);
    }

    @Override
    public boolean exists(Long chatId) {
        return sessions.containsKey(chatId);
    }
}
