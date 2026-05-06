package backend.academy.linktracker.bot.consumer;

public interface ProcessedEventRepository {
    boolean isProcessed(String eventId);

    void markProcessed(String eventId);
}
