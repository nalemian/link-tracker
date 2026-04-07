package backend.academy.linktracker.scrapper.service.exception;

public class TagNotFoundException extends RuntimeException {
    public TagNotFoundException(String name) {
        super("Tag not found: " + name);
    }
}
