package backend.academy.linktracker.scrapper.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Конфигурация Scrapper.
 * Используется для хранения URLs клиентов.
 */
@ConfigurationProperties(prefix = "app.clients")
public record ScrapperProperties(String botBaseUrl, String githubBaseUrl, String stackoverflowBaseUrl) {}
