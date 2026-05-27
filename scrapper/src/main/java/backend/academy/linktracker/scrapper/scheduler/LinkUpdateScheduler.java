package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.configuration.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.model.FailedLink;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.service.Formatter;
import backend.academy.linktracker.scrapper.service.LinkCheckSchedulerService;
import backend.academy.linktracker.scrapper.service.LinkNotificationService;
import backend.academy.linktracker.scrapper.service.LinkUpdateService;
import backend.academy.linktracker.scrapper.service.UpdateSender;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Планировщик проверки обновлений отслеживаемых ссылок.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(value = "spring.task.scheduling.enabled", havingValue = "true")
public class LinkUpdateScheduler {
    private final UpdateSender updateSender;
    private final LinkUpdateService linkUpdateService;
    private final LinkNotificationService linkNotificationService;
    private final SchedulerProperties schedulerProperties;
    private final LinkCheckSchedulerService schedulerService;
    private final ExecutorService executor;
    private final Formatter formatter;

    @Scheduled(fixedDelayString = "${app.scheduler.interval-ms}")
    public void checkUpdates() {
        int offset = 0;
        int batchSize = schedulerProperties.getBatchSize();
        while (true) {
            List<TrackedLink> batch = schedulerService.getNextBatch(offset);
            if (batch.isEmpty()) break;
            List<Future<?>> tasks = new ArrayList<>();
            List<FailedLink> failedLinks = Collections.synchronizedList(new ArrayList<>());
            for (TrackedLink link : batch) {
                tasks.add(executor.submit(() -> processLink(link, failedLinks)));
            }
            for (Future<?> task : tasks) {
                try {
                    task.get();
                } catch (Exception e) {
                    log.error("Error while waiting link", e);
                }
            }
            if (!failedLinks.isEmpty()) {
                for (FailedLink link : failedLinks) {
                    String report = "Failed to process link:\n- " + link.url() + " (" + link.error() + ")\n";
                    LinkUpdate update = new LinkUpdate(null, null, report, link.chatIds());
                    updateSender.send(update);
                }
                failedLinks.clear();
            }
            offset += batchSize;
        }
    }

    private void processLink(TrackedLink link, List<FailedLink> failedLinks) {
        try {
            var updateInfo = linkUpdateService.getUpdate(link.url());
            OffsetDateTime actualLastUpdated = updateInfo.updatedAt();
            if (link.lastUpdatedAt() == null) {
                linkNotificationService.markChecked(link, actualLastUpdated);
                return;
            }
            if (actualLastUpdated.isAfter(link.lastUpdatedAt())) {
                String message = formatter.format(updateInfo);
                linkNotificationService.saveUpdateAndNotification(
                        link, actualLastUpdated, message, updateInfo.username());

                log.atInfo()
                        .addKeyValue("link_id", link.id())
                        .addKeyValue("url", link.url())
                        .addKeyValue("old_last_updated_at", link.lastUpdatedAt())
                        .addKeyValue("new_last_updated_at", actualLastUpdated)
                        .log("Link update detected and notification sent");
            }

        } catch (Exception e) {
            failedLinks.add(new FailedLink(link.id(), link.url().toString(), e.getMessage(), link.chatIds()));
            log.atError()
                    .addKeyValue("link_id", link.id())
                    .addKeyValue("url", link.url())
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .addKeyValue("message", e.getMessage())
                    .log("Failed to process tracked link");
        }
    }
}
