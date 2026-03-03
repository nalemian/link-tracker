package backend.academy.linktracker.bot.repository;

import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;

/**
 * In-memory реализация репозитория пользователей.
 */
@Repository
public class LocalUserRepository implements UserRepository {
    private final Set<Long> users = new HashSet<>();

    @Override
    public boolean exists(Long id) {
        return users.contains(id);
    }

    @Override
    public void save(Long id) {
        users.add(id);
    }
}
