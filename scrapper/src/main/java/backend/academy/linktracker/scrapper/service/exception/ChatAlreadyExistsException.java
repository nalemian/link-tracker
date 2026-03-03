package backend.academy.linktracker.scrapper.service.exception;

public class ChatAlreadyExistsException extends RuntimeException {
    public ChatAlreadyExistsException(Long chatId) {
        super("Chat already exists: " + chatId);
    }
}
