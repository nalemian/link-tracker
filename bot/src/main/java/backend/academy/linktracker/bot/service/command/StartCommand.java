package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.service.MessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Обработчик команды /start.
 */
@Component
@RequiredArgsConstructor
public class StartCommand implements Command {
    private final MessageSender messageSender;

    @Override
    public String name() {
        return "/start";
    }

    @Override
    public String description() {
        return "начать пользование";
    }

    @Override
    public void handle(Long id) {
        messageSender.send(id, "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.");
    }
}
