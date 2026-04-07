package backend.academy.linktracker.scrapper.service.exception;

import java.net.URI;

public class LinkNotFoundException extends RuntimeException {
    public LinkNotFoundException(URI link) {
        super("The link is not found: " + link);
    }
}
