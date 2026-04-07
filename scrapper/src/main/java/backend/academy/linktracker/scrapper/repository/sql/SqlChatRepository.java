package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.access-type", havingValue = "SQL")
public class SqlChatRepository implements ChatRepository {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean exists(Long chatId) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM chats WHERE id = ?", Integer.class, chatId);
        return count != null && count > 0;
    }

    @Override
    public void add(Long chatId) {
        jdbcTemplate.update("INSERT INTO chats(id) VALUES (?)", chatId);
    }

    @Override
    public void remove(Long chatId) {
        jdbcTemplate.update("DELETE FROM chats WHERE id = ?", chatId);
    }
}
