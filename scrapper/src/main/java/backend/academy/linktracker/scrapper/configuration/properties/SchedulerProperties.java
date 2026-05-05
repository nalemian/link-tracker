package backend.academy.linktracker.scrapper.configuration.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.scheduler")
public class SchedulerProperties {
    private long intervalMs;
    private int batchSize;
    private int threads;
}
