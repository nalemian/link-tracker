package backend.academy.linktracker.scrapper.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkUpdateService;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Тесты планировщика проверки обновлений ссылок.
 */
class LinkUpdateSchedulerTest {

    /**
     * Планировщик отправляет обновление только пользователям, которые следят за ссылкой.
     * Проверяет, что другие не получают уведомления.
     */
    @Test
    void sendUpdatesToUsersTrackingTheLink() {
        LinkRepository repo = mock(LinkRepository.class);
        BotClient botClient = mock(BotClient.class);
        LinkUpdateService updateService = mock(LinkUpdateService.class);
        LinkUpdateScheduler scheduler = new LinkUpdateScheduler(repo, botClient, updateService);
        var now = OffsetDateTime.now();
        var updatedLink =
                new LinkEntity(1L, 1L, URI.create("https://github.com/test/repo1"), List.of(), now.minusHours(1));
        var notUpdatedLink = new LinkEntity(2L, 2L, URI.create("https://github.com/test/repo2"), List.of(), now);
        when(repo.findAllLinks()).thenReturn(List.of(updatedLink, notUpdatedLink));
        when(updateService.getLastUpdate(updatedLink.link())).thenReturn(now);
        when(updateService.getLastUpdate(notUpdatedLink.link())).thenReturn(now.minusMinutes(1));
        scheduler.checkUpdates();
        var captor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(botClient, times(1)).sendUpdate(captor.capture());
        var sentUpdate = captor.getValue();
        assertThat(sentUpdate.tgChatIds()).containsExactly(1L);
        assertThat(sentUpdate.tgChatIds()).doesNotContain(2L);
    }

    /**
     * Scrapper корректно обрабатывает ошибочный ответ внешнего API.
     */
    @Test
    void handleExternalApiErrorWithoutCrash() {
        LinkRepository repo = mock(LinkRepository.class);
        BotClient botClient = mock(BotClient.class);
        LinkUpdateService updateService = mock(LinkUpdateService.class);
        LinkUpdateScheduler scheduler = new LinkUpdateScheduler(repo, botClient, updateService);
        var link = new LinkEntity(
                1L,
                1L,
                URI.create("https://github.com/test/repo"),
                List.of(),
                OffsetDateTime.now().minusHours(1));
        when(repo.findAllLinks()).thenReturn(List.of(link));
        when(updateService.getLastUpdate(link.link())).thenThrow(new RuntimeException("API error"));
        assertThatCode(scheduler::checkUpdates).doesNotThrowAnyException();
        verify(botClient, never()).sendUpdate(any());
    }
}
