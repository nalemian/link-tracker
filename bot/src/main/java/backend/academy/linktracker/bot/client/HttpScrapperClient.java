package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.client.dto.AddLinkRequest;
import backend.academy.linktracker.bot.client.dto.LinkResponse;
import backend.academy.linktracker.bot.client.dto.ListLinksResponse;
import backend.academy.linktracker.bot.client.dto.RemoveLinkRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.net.URI;
import java.util.List;

@Component
@RequiredArgsConstructor
public class HttpScrapperClient implements ScrapperClient {

    private final RestClient restClient;

    @Override
    public void registerChat(Long chatId) {
        restClient.post()
            .uri("/tg-chat/{id}", chatId)
            .retrieve()
            .toBodilessEntity();
    }

    @Override
    public void deleteChat(Long chatId) {
        restClient.delete()
            .uri("/tg-chat/{id}", chatId)
            .retrieve()
            .toBodilessEntity();
    }

    @Override
    public void addLink(Long chatId, URI link, List<String> tags) {
        restClient.post()
            .uri("/links")
            .header("Tg-Chat-Id", chatId.toString())
            .body(new AddLinkRequest(link, tags))
            .retrieve()
            .toBodilessEntity();
    }

    @Override
    public void removeLink(Long chatId, URI link) {
        restClient.method(HttpMethod.DELETE)
            .uri("/links")
            .header("Tg-Chat-Id", chatId.toString())
            .body(new RemoveLinkRequest(link))
            .retrieve()
            .toBodilessEntity();
    }

    @Override
    public List<URI> getLinks(Long chatId) {
        var response = restClient.get()
            .uri("/links")
            .header("Tg-Chat-Id", chatId.toString())
            .retrieve()
            .body(ListLinksResponse.class);

        if (response == null || response.links() == null || response.links().isEmpty()) {
            return List.of();
        }
        return response.links().stream()
            .map(LinkResponse::url)
            .toList();
    }
}
