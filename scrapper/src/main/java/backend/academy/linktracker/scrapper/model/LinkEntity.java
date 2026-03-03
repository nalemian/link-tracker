package backend.academy.linktracker.scrapper.model;

import java.net.URI;
import java.util.List;

/**
 * Модель для хранения отслеживаемой ссылки.
 * Используется в слое репозитория, не является DTO.
 */
public record LinkEntity(Long id, URI link, List<String> tags, List<String> filters) {}
