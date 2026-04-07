package backend.academy.linktracker.scrapper.repository;

/**
 * Репозиторий Telegram-чатов.
 */
public interface ChatRepository {
    /**
     * Проверяет существование чата.
     */
    boolean exists(Long chatId);

    /**
     * Добавляет новый чат.
     */
    void add(Long chatId);

    /**
     * Удаляет чат.
     */
    void remove(Long chatId);
}
