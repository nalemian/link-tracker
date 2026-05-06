package backend.academy.linktracker.scrapper.service.http;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * HTTP-реализация отправки уведомлений scrapper → bot
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.message-transport", havingValue = "http")
public class HttpUpdateSender implements UpdateSender {
    private final BotClient botClient;

    @Override
    public void send(LinkUpdate update) {
        botClient.sendUpdate(update);
    }
}
