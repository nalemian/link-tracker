package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;

/**
 *  Интерфейс для сервиса отправки уведомлений scrapper → bot
 */
public interface UpdateSender {
    void send(LinkUpdate update);
}
