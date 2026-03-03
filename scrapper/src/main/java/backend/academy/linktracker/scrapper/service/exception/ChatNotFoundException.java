package backend.academy.linktracker.scrapper.service.exception;

public class ChatNotFoundException extends RuntimeException {
    public ChatNotFoundException(Long chatId) {
        super("Chat not found: " + chatId);
    }
}
