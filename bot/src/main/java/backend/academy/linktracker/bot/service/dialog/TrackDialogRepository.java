package backend.academy.linktracker.bot.service.dialog;

public interface TrackDialogRepository {
    TrackDialogState find(Long chatId);

    void save(TrackDialogState session);

    void remove(Long chatId);

    boolean exists(Long chatId);
}
