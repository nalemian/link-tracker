package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.service.MessageSender;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;

/**
 * Обработчик команды /help.
 */
@Component
@RequiredArgsConstructor
public class HelpCommand implements Command {
    private final MessageSender messageSender;

    @Setter
    private List<Command> commands;

    @Override
    public String name() {
        return "/help";
    }

    @Override
    public String description() {
        return "список команд";
    }

    @Override
    public void handle(Long id, String[] args) {
        String helpText = commands.stream()
                .filter(cmd -> !"unknown".equals(cmd.name()))
                .map(cmd -> cmd.name() + " - " + cmd.description())
                .collect(Collectors.joining("\n", "Доступные команды:\n", ""));
        messageSender.send(id, helpText);
    }
}
