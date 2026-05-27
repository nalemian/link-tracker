package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.commons.configuration.ReliableHttpExecutor;
import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * HTTP-клиент для отправки уведомлений в Bot Service.
 */
@Component
@Slf4j
public class BotClient {
    private static final String NAME = "bot";

    private final RestClient restClient;
    private final ReliableHttpExecutor httpExecutor;

    public BotClient(@Qualifier("botRestClient") RestClient restClient, ReliableHttpExecutor httpExecutor) {
        this.restClient = restClient;
        this.httpExecutor = httpExecutor;
    }

    public void sendUpdate(LinkUpdate update) {
        try {
            httpExecutor.execute(NAME, () -> restClient
                    .post()
                    .uri("/updates")
                    .body(update)
                    .retrieve()
                    .toBodilessEntity());

            log.atInfo()
                    .addKeyValue("link id", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("chat ids count", update.tgChatIds().size())
                    .log("Sent link update to bot");

        } catch (RuntimeException e) {
            log.atError()
                    .addKeyValue("link id", update.id())
                    .addKeyValue("url", update.url())
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Failed to send update to bot");

            throw new RuntimeException("Failed to send update to bot", e);
        }
    }
}
