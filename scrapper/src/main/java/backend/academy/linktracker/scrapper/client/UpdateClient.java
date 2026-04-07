package backend.academy.linktracker.scrapper.client;

import java.net.URI;
import java.time.OffsetDateTime;

public interface UpdateClient {
    boolean supports(URI uri);

    OffsetDateTime getLastUpdate(URI uri);
}
