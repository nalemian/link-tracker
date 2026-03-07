package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * HTTP-клиент для отправки уведомлений в Bot Service.
 */
@Component
@Slf4j
public class BotClient {

    private final RestClient restClient;

    public BotClient(@Qualifier("botRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public void sendUpdate(LinkUpdate update) {
        try {
            restClient.post().uri("/updates").body(update).retrieve().toBodilessEntity();

            log.atInfo()
                    .addKeyValue("link id", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chat ids count", update.tgChatIds().size())
                    .log("Sent link update to bot");

        } catch (RestClientException e) {
            log.atError()
                    .addKeyValue("link id", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Failed to send update to bot");

            throw new RuntimeException("Failed to send update to bot", e);
        }
    }
}
