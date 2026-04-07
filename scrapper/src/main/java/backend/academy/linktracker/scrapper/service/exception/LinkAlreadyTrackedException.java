package backend.academy.linktracker.scrapper.service.exception;

import java.net.URI;

public class LinkAlreadyTrackedException extends RuntimeException {
    public LinkAlreadyTrackedException(URI link) {
        super("The link is already being tracked: " + link);
    }
}
