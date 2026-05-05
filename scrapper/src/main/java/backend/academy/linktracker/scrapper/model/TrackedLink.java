package backend.academy.linktracker.scrapper.model;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Модель отслеживаемой ссылки для scheduler
 */
public record TrackedLink(Long id, URI url, OffsetDateTime lastUpdatedAt, List<Long> chatIds) {}
