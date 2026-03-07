package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.UpdateClient;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LinkUpdateService {

    private final List<UpdateClient> clients;

    public OffsetDateTime getLastUpdate(URI uri) {
        return clients.stream()
                .filter(client -> client.supports(uri))
                .findFirst()
                .orElseThrow()
                .getLastUpdate(uri);
    }
}
