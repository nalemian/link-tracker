package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.bot.service.dialog.TrackDialogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UntrackCommand implements Command {

    private final MessageSender sender;
    private final TrackDialogService dialogService;

    @Override
    public String name() {
        return "/untrack";
    }

    @Override
    public String description() {
        return "убрать отслеживание ссылки (/untrack <url>)";
    }

    @Override
    public void handle(Long id, String[] args) {
        if (args.length == 0) {
            sender.send(id, "Укажите ссылку: /untrack <url>");
            return;
        }
        dialogService.untrack(id, args[0]);
    }
}
