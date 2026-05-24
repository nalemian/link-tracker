package backend.academy.linktracker.scrapper.configuration.properties;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.valkey")
public record ValkeyProperties(Cache cache) {

    public record Cache(boolean enabled, Duration ttl, ClientSide clientSide) {}

    public record ClientSide(boolean enabled, int maxSize) {}
}
