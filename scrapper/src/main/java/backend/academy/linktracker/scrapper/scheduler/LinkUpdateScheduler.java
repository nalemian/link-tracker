package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkUpdateService;
import java.time.OffsetDateTime;
import java.util.List;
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
@ConditionalOnProperty(value = "spring.task.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class LinkUpdateScheduler {
    private final LinkRepository linkRepository;
    private final BotClient botClient;
    private final LinkUpdateService linkUpdateService;

    @Scheduled(fixedDelay = 30000)
    public void checkUpdates() {
        List<LinkEntity> links = linkRepository.findAllLinks();
        log.atInfo().addKeyValue("links_count", links.size()).log("Checking scheduled link updates");

        for (LinkEntity link : links) {
            try {
                OffsetDateTime actualLastUpdated = linkUpdateService.getLastUpdate(link.link());
                if (link.lastUpdatedAt() == null) {
                    linkRepository.updateLastUpdated(link.chatId(), link.link(), actualLastUpdated);

                    log.atDebug()
                            .addKeyValue("link_id", link.id())
                            .addKeyValue("url", link.link())
                            .addKeyValue("last_updated_at", actualLastUpdated)
                            .log("Initial lastUpdated value stored for link");

                    continue;
                }

                if (actualLastUpdated.isAfter(link.lastUpdatedAt())) {
                    linkRepository.updateLastUpdated(link.chatId(), link.link(), actualLastUpdated);

                    LinkUpdate update = new LinkUpdate(
                            link.id(), link.link(), "Обнаружено обновление по ссылке", List.of(link.chatId()));

                    botClient.sendUpdate(update);

                    log.atInfo()
                            .addKeyValue("link_id", link.id())
                            .addKeyValue("url", link.link())
                            .addKeyValue("chat_id", link.chatId())
                            .addKeyValue("old_last_updated_at", link.lastUpdatedAt())
                            .addKeyValue("new_last_updated_at", actualLastUpdated)
                            .log("Link update detected and notification sent");
                }

            } catch (Exception e) {
                log.atError()
                        .addKeyValue("link_id", link.id())
                        .addKeyValue("url", link.link())
                        .addKeyValue("chat_id", link.chatId())
                        .addKeyValue("exception", e.getClass().getSimpleName())
                        .addKeyValue("message", e.getMessage())
                        .log("Failed to process tracked link");
            }
        }
    }
}
