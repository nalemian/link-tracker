package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LinkNotificationService {
    private final LinkRepository linkRepository;
    private final UpdateSender updateSender;

    @Transactional
    public void markChecked(TrackedLink link, OffsetDateTime actualLastUpdated) {
        linkRepository.updateLastUpdated(null, link.url(), actualLastUpdated);
    }

    @Transactional
    public void saveUpdateAndNotification(
            TrackedLink link, OffsetDateTime actualLastUpdated, String message, String author) {
        linkRepository.updateLastUpdated(null, link.url(), actualLastUpdated);
        updateSender.send(new LinkUpdate(link.id(), link.url(), message, link.chatIds(), author));
    }
}
