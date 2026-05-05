package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Репозиторий для хранения ссылок, отслеживаемых чатами.
 */
public interface LinkRepository {
    /**
     * Проверяет, отслеживается ли ссылка в указанном чате.
     */
    boolean isTracked(Long chatId, URI link);

    /**
     * Сохраняет новую ссылку для отслеживания.
     */
    LinkEntity save(Long chatId, URI link, List<String> tags);

    /**
     * Убирает отслеживание ссылки.
     */
    LinkEntity remove(Long chatId, URI link);

    /**
     * Возвращает все ссылки, отслеживаемые пользователем.
     */
    List<LinkEntity> findUserLinks(Long chatId);

    /**
     * Удаляет все ссылки, связанные с указанным чатом.
     */
    void removeAll(Long chatId);

    /**
     * Возвращает все отслеживаемые ссылки.
     */
    List<LinkEntity> findAllLinks();

    void updateLastUpdated(Long chatId, URI link, OffsetDateTime time);

    List<TrackedLink> findTrackedLinksBatch(int limit, int offset);
}
