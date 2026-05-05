package backend.academy.linktracker.scrapper.service.http;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * HTTP-реализация отправки уведомлений scrapper → bot
 */
@Component
@RequiredArgsConstructor
public class HttpUpdateSender implements UpdateSender {
    private final BotClient botClient;

    @Override
    public void send(LinkUpdate update) {
        botClient.sendUpdate(update);
    }
}
