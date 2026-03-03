package backend.academy.linktracker.bot.repository;

/**
 * Интерфейс хранилища пользователей бота.
 */
public interface UserRepository {
    boolean exists(Long id);

    void save(Long id);
}
