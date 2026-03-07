package backend.academy.linktracker.bot.service.command;

/**
 * Интерфейс обработчика команды.
 * Каждая реализация соответствует одной команде.
 */
public interface Command {
    String name();

    String description();

    /**
     * Выполняет команду для указанного чата.
     *
     * @param id идентификатор чата
     * @param args дополнительные аргументы команды
     */
    void handle(Long id, String[] args);
}
