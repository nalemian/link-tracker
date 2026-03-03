package backend.academy.linktracker.bot.service;

/**
 * Интерфейс для отправки сообщений пользователю.
 * Позволяет командам не зависеть от конкретного доставщика данных.
 */
public interface MessageSender {
    /**
     * Отправляет текстовое сообщение в чат.
     * @param chatId идентификатор чата
     * @param text текст сообщения
     */
    void send(Long chatId, String text);
}
