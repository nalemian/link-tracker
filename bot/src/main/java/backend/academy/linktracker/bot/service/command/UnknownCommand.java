package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.service.MessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Обработчик незнакомых команд.
 */
@Component
@RequiredArgsConstructor
public class UnknownCommand implements Command {

    private final MessageSender messageSender;

    @Override
    public String name() {
        return "unknown";
    }

    @Override
    public String description() {
        return "неизвестная команда";
    }

    @Override
    public void handle(Long id, String[] args) {
        messageSender.send(id, "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.");
    }
}
