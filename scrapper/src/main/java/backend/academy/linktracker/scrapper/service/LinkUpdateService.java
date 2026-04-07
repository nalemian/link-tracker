package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.UpdateClient;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Делегирует получение lastUpdated соответствующему клиенту.
 */
@Service
@RequiredArgsConstructor
public class LinkUpdateService {

    private final List<UpdateClient> clients;

    public OffsetDateTime getLastUpdate(URI url) {
        return clients.stream()
                .filter(client -> client.supports(url))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported link " + url))
                .getLastUpdate(url);
    }
}
