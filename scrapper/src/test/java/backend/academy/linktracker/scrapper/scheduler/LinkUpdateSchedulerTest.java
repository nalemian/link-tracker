package backend.academy.linktracker.scrapper.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.configuration.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.Formatter;
import backend.academy.linktracker.scrapper.service.LinkCheckSchedulerService;
import backend.academy.linktracker.scrapper.service.LinkNotificationService;
import backend.academy.linktracker.scrapper.service.LinkUpdateService;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Тесты планировщика проверки обновлений ссылок.
 */
class LinkUpdateSchedulerTest {

    private Formatter formatter;
    private LinkRepository repo;
    private LinkUpdateService updateService;
    private LinkNotificationService notificationService;
    private UpdateSender updateSender;
    private LinkCheckSchedulerService schedulerService;
    private SchedulerProperties properties;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        formatter = new Formatter();
        repo = mock(LinkRepository.class);
        updateService = mock(LinkUpdateService.class);
        updateSender = mock(UpdateSender.class);
        notificationService = new LinkNotificationService(repo, updateSender);
        schedulerService = mock(LinkCheckSchedulerService.class);
        properties = new SchedulerProperties();
    }

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdown();
        }
    }

    /**
     * Планировщик отправляет обновление только пользователям, которые следят за ссылкой.
     * Проверяет, что другие не получают уведомления.
     */
    @Test
    void sendUpdatesToUsersTrackingTheLink() {
        executor = Executors.newSingleThreadExecutor();
        properties.setBatchSize(100);
        LinkUpdateScheduler scheduler = new LinkUpdateScheduler(
                updateSender, updateService, notificationService, properties, schedulerService, executor, formatter);
        var now = OffsetDateTime.now();
        var updatedLink =
                new TrackedLink(1L, URI.create("https://github.com/test/repo1"), now.minusHours(1), List.of(1L));
        var notUpdatedLink = new TrackedLink(2L, URI.create("https://github.com/test/repo2"), now, List.of(2L));
        when(schedulerService.getNextBatch(0)).thenReturn(List.of(updatedLink, notUpdatedLink));
        when(schedulerService.getNextBatch(100)).thenReturn(List.of());
        when(updateService.getUpdate(updatedLink.url()))
                .thenReturn(new UpdateInfo(now, "title", "user", now, "content", UpdateInfo.SourceType.GITHUB));
        when(updateService.getUpdate(notUpdatedLink.url()))
                .thenReturn(new UpdateInfo(
                        now.minusMinutes(1),
                        "title",
                        "user",
                        now.minusMinutes(1),
                        "content",
                        UpdateInfo.SourceType.GITHUB));
        scheduler.checkUpdates();
        var captor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(updateSender, times(1)).send(captor.capture());
        var sentUpdate = captor.getValue();
        assertThat(sentUpdate.tgChatIds()).containsExactly(1L);
        assertThat(sentUpdate.tgChatIds()).doesNotContain(2L);
    }

    /**
     * Scrapper корректно обрабатывает ошибочный ответ внешнего API.
     */
    @Test
    void handleExternalApiErrorWithoutCrash() {
        executor = Executors.newSingleThreadExecutor();
        properties.setBatchSize(100);
        LinkUpdateScheduler scheduler = new LinkUpdateScheduler(
                updateSender, updateService, notificationService, properties, schedulerService, executor, formatter);
        var link = new TrackedLink(
                1L,
                URI.create("https://github.com/test/repo"),
                OffsetDateTime.now().minusHours(1),
                List.of(1L));

        when(schedulerService.getNextBatch(0)).thenReturn(List.of(link));
        when(schedulerService.getNextBatch(100)).thenReturn(List.of());
        when(updateService.getUpdate(link.url())).thenThrow(new RuntimeException("API error"));
        assertThatCode(scheduler::checkUpdates).doesNotThrowAnyException();
    }

    /**
     * Проверяет, что ошибка при обработке одной ссылки не влияет на остальные
     */
    @Test
    void processOtherLinksWhenOneFails() {
        executor = Executors.newFixedThreadPool(2);
        properties.setBatchSize(2);

        LinkUpdateScheduler scheduler = new LinkUpdateScheduler(
                updateSender, updateService, notificationService, properties, schedulerService, executor, formatter);
        var now = OffsetDateTime.now();
        var goodLink = new TrackedLink(1L, URI.create("https://github.com/good"), now.minusHours(1), List.of(1L));
        var badLink = new TrackedLink(2L, URI.create("https://github.com/bad"), now.minusHours(1), List.of(2L));
        when(schedulerService.getNextBatch(0)).thenReturn(List.of(goodLink, badLink));
        when(schedulerService.getNextBatch(2)).thenReturn(List.of());
        when(updateService.getUpdate(goodLink.url()))
                .thenReturn(new UpdateInfo(now, "title", "user", now, "content", UpdateInfo.SourceType.GITHUB));
        when(updateService.getUpdate(badLink.url())).thenThrow(new RuntimeException("API error"));
        scheduler.checkUpdates();
        verify(updateSender, atLeastOnce()).send(any());
    }

    /**
     * Проверяет, что ссылки обрабатываются батчами
     */
    @Test
    void processLinksInBatches() {
        executor = Executors.newSingleThreadExecutor();
        properties.setBatchSize(1);
        LinkUpdateScheduler scheduler = new LinkUpdateScheduler(
                updateSender, updateService, notificationService, properties, schedulerService, executor, formatter);
        var now = OffsetDateTime.now();
        var link1 = new TrackedLink(1L, URI.create("https://github.com/1"), now.minusHours(1), List.of(1L));
        var link2 = new TrackedLink(2L, URI.create("https://github.com/2"), now.minusHours(1), List.of(2L));
        when(schedulerService.getNextBatch(0)).thenReturn(List.of(link1));
        when(schedulerService.getNextBatch(1)).thenReturn(List.of(link2));
        when(schedulerService.getNextBatch(2)).thenReturn(List.of());
        when(updateService.getUpdate(any()))
                .thenReturn(new UpdateInfo(now, "title", "user", now, "content", UpdateInfo.SourceType.GITHUB));
        scheduler.checkUpdates();
        verify(schedulerService, times(3)).getNextBatch(anyInt());
    }
}
