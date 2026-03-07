package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.bot.service.dialog.TrackDialogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CancelCommand implements Command {

    private final TrackDialogService dialogService;
    private final MessageSender sender;

    @Override
    public String name() {
        return "/cancel";
    }

    @Override
    public String description() {
        return "прервать текущий процесс";
    }

    @Override
    public void handle(Long id, String[] args) {
        if (dialogService.isActive(id)) {
            dialogService.cancel(id);
            sender.send(id, "Процесс отменён.");
        } else {
            sender.send(id, "Нет активного процесса.");
        }
    }
}
