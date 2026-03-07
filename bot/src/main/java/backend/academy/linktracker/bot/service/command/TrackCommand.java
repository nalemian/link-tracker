package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.service.dialog.TrackDialogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrackCommand implements Command {

    private final TrackDialogService dialogService;

    @Override
    public String name() {
        return "/track";
    }

    @Override
    public String description() {
        return "начать отслеживание ссылки";
    }

    @Override
    public void handle(Long id, String[] args) {
        dialogService.start(id);
    }
}
