package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.configuration.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Получает батч ссылок и передаёт их на обработку
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LinkCheckSchedulerService {
    private final LinkRepository linkRepository;
    private final SchedulerProperties schedulerProperties;

    public List<TrackedLink> getNextBatch(int offset) {
        int batchSize = schedulerProperties.getBatchSize();
        List<TrackedLink> trackedLinks = linkRepository.findTrackedLinksBatch(batchSize, offset);
        log.atInfo()
                .addKeyValue("offset", offset)
                .addKeyValue("batch_size", batchSize)
                .addKeyValue("links_count", trackedLinks.size())
                .log("Loaded batch of tracked links");

        return trackedLinks;
    }
}
