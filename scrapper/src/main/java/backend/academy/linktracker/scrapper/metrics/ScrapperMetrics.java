package backend.academy.linktracker.scrapper.metrics;

import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScrapperMetrics {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScrapperMetrics.class);
    private static final double[] DURATION_BUCKETS_MS = {10, 50, 100, 250, 500, 1000, 2500, 5000, 10000};

    private final MeterRegistry meterRegistry;
    private final LinkRepository linkRepository;
    private final AtomicLong githubTrackedLinks = new AtomicLong();
    private final AtomicLong stackoverflowTrackedLinks = new AtomicLong();

    public ScrapperMetrics(MeterRegistry meterRegistry, LinkRepository linkRepository) {
        this.meterRegistry = meterRegistry;
        this.linkRepository = linkRepository;
        registerTrackedLinksGauge(githubTrackedLinks, "github");
        registerTrackedLinksGauge(stackoverflowTrackedLinks, "stackoverflow");
    }

    @Scheduled(fixedDelayString = "${app.metrics.tracked-links-refresh-ms:10000}")
    void refreshTrackedLinks() {
        try {
            var links = linkRepository.findAllLinks();
            githubTrackedLinks.set(countTrackedLinks(links, "github"));
            stackoverflowTrackedLinks.set(countTrackedLinks(links, "stackoverflow"));
        } catch (RuntimeException exception) {
            LOGGER.warn("Failed to refresh tracked links metrics", exception);
        }
    }

    public void incrementApiRequest(String source) {
        Counter.builder("api_requests_total")
                .description("Total number of requests received by Scrapper API")
                .tag("source", source)
                .register(meterRegistry)
                .increment();
    }

    public void recordRequestDuration(String scope, String scopeType, Duration duration) {
        requestDuration(scope, scopeType).record(duration.toNanos() / 1_000_000.0);
    }

    public void recordRequestDuration(String scope, String scopeType, Runnable operation) {
        long started = System.nanoTime();
        try {
            operation.run();
        } finally {
            recordRequestDuration(scope, scopeType, Duration.ofNanos(System.nanoTime() - started));
        }
    }

    public <T> T recordRequestDuration(String scope, String scopeType, Callable<T> operation) {
        long started = System.nanoTime();
        try {
            return operation.call();
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        } finally {
            recordRequestDuration(scope, scopeType, Duration.ofNanos(System.nanoTime() - started));
        }
    }

    private DistributionSummary requestDuration(String scope, String scopeType) {
        return DistributionSummary.builder("request_duration_ms_total")
                .description("Scrapper operation duration in milliseconds")
                .tag("scope", scope)
                .tag("scope_type", scopeType)
                .serviceLevelObjectives(DURATION_BUCKETS_MS)
                .publishPercentileHistogram()
                .register(meterRegistry);
    }

    private void registerTrackedLinksGauge(AtomicLong value, String source) {
        Gauge.builder("links_on_track_total", value, AtomicLong::get)
                .description("Number of links being monitored")
                .tag("tracked_source", source)
                .register(meterRegistry);
    }

    private long countTrackedLinks(Iterable<? extends LinkEntity> links, String source) {
        return java.util.stream.StreamSupport.stream(links.spliterator(), false)
                .map(link -> link.link())
                .map(URI::getHost)
                .filter(host -> host != null)
                .map(String::toLowerCase)
                .filter(host -> isSource(host, source))
                .count();
    }

    private boolean isSource(String host, String source) {
        return switch (source) {
            case "github" -> host.equals("github.com") || host.endsWith(".github.com");
            case "stackoverflow" -> host.equals("stackoverflow.com") || host.endsWith(".stackoverflow.com");
            default -> false;
        };
    }
}
