package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.model.UpdateInfo;
import java.net.URI;

public interface UpdateClient {
    boolean supports(URI uri);

    UpdateInfo getLastUpdate(URI uri);
}
