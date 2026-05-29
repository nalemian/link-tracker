package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.UpdateClient;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import java.net.URI;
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
    private final ScrapperMetrics metrics;

    public UpdateInfo getUpdate(URI url) {
        UpdateClient selectedClient = clients.stream()
                .filter(client -> client.supports(url))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported link " + url));
        return metrics.recordRequestDuration(
                "external_source", sourceType(url), () -> selectedClient.getLastUpdate(url));
    }

    private String sourceType(URI uri) {
        String host = uri.getHost();
        if (host == null) {
            return "unknown";
        }
        String normalized = host.toLowerCase();
        if (normalized.equals("github.com") || normalized.endsWith(".github.com")) {
            return "github";
        }
        if (normalized.equals("stackoverflow.com") || normalized.endsWith(".stackoverflow.com")) {
            return "stackoverflow";
        }
        return normalized;
    }
}
