package backend.academy.linktracker.scrapper.model;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Модель для хранения отслеживаемой ссылки.
 * Используется в слое репозитория, не является DTO.
 */
public record LinkEntity(Long id, Long chatId, URI link, List<String> tags, OffsetDateTime lastUpdatedAt) {}
