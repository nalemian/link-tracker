package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.client.dto.AddLinkRequest;
import backend.academy.linktracker.bot.client.dto.LinkResponse;
import backend.academy.linktracker.bot.client.dto.ListLinksResponse;
import backend.academy.linktracker.bot.client.dto.RemoveLinkRequest;
import backend.academy.linktracker.bot.client.exception.ChatNotFoundException;
import backend.academy.linktracker.bot.client.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.bot.client.exception.LinkNotFoundException;
import backend.academy.linktracker.bot.client.exception.ScrapperClientException;
import backend.academy.linktracker.bot.metrics.BotMetrics;
import backend.academy.linktracker.commons.configuration.ReliableHttpExecutor;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * HTTP-клиент для взаимодействия с Scrapper API.
 */
@Component
@RequiredArgsConstructor
public class HttpScrapperClient implements ScrapperClient {
    private static final String NAME = "scrapper";

    private final RestClient restClient;
    private final ReliableHttpExecutor httpExecutor;
    private final BotMetrics metrics;

    @Override
    public void registerChat(Long chatId) {
        metrics.recordCommandDuration(
                "scrapper_sync_api",
                "registerChat",
                () -> httpExecutor.execute(NAME, () -> restClient
                        .post()
                        .uri("/tg-chat/{id}", chatId)
                        .retrieve()
                        .toBodilessEntity()));
    }

    @Override
    public void deleteChat(Long chatId) {
        metrics.recordCommandDuration(
                "scrapper_sync_api",
                "deleteChat",
                () -> httpExecutor.execute(NAME, () -> restClient
                        .delete()
                        .uri("/tg-chat/{id}", chatId)
                        .retrieve()
                        .toBodilessEntity()));
    }

    @Override
    public void addLink(Long chatId, URI link, List<String> tags) {
        try {
            metrics.recordCommandDuration(
                    "scrapper_sync_api",
                    "addLink",
                    () -> httpExecutor.execute(NAME, () -> restClient
                            .post()
                            .uri("/list")
                            .header("Tg-Chat-Id", chatId.toString())
                            .body(new AddLinkRequest(link, tags))
                            .retrieve()
                            .toBodilessEntity()));
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 409) {
                throw new LinkAlreadyTrackedException();
            }
            if (e.getStatusCode().value() == 404) {
                throw new ChatNotFoundException();
            }
            throw new ScrapperClientException();
        }
    }

    @Override
    public void removeLink(Long chatId, URI link) {
        try {
            metrics.recordCommandDuration(
                    "scrapper_sync_api",
                    "removeLink",
                    () -> httpExecutor.execute(NAME, () -> restClient
                            .method(HttpMethod.DELETE)
                            .uri("/list")
                            .header("Tg-Chat-Id", chatId.toString())
                            .body(new RemoveLinkRequest(link))
                            .retrieve()
                            .toBodilessEntity()));
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                String body = e.getResponseBodyAsString();
                if (body.contains("Chat")) {
                    throw new ChatNotFoundException();
                }
                throw new LinkNotFoundException();
            }
            throw new ScrapperClientException();
        }
    }

    @Override
    public List<LinkResponse> getLinks(Long chatId) {
        try {
            var response = metrics.recordCommandDuration(
                    "scrapper_sync_api",
                    "getLinks",
                    () -> httpExecutor.execute(NAME, () -> restClient
                            .get()
                            .uri("/list")
                            .header("Tg-Chat-Id", chatId.toString())
                            .retrieve()
                            .body(ListLinksResponse.class)));

            if (response == null || response.links() == null || response.links().isEmpty()) {
                return List.of();
            }
            return response.links();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new ChatNotFoundException();
            }
            throw new ScrapperClientException();
        }
    }
}
