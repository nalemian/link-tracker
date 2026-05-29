package backend.academy.linktracker.commons.configuration;

import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {
    private static final String HTTP_SERVER_ACTIVE_REQUESTS = "http.server.requests.active";

    @Bean
    MeterFilter disableActiveHttpRequestsMetric() {
        return MeterFilter.deny(id -> id.getName().equals(HTTP_SERVER_ACTIVE_REQUESTS));
    }
}
