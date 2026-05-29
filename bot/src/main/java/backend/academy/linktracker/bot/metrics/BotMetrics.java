package backend.academy.linktracker.bot.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.concurrent.Callable;
import org.springframework.stereotype.Component;

@Component
public class BotMetrics {
    private static final double[] DURATION_BUCKETS_MS = {10, 50, 100, 250, 500, 1000, 2500, 5000, 10000};
    private final MeterRegistry meterRegistry;
    private final Counter telegramRequests;
    private final Counter sentNotifications;

    public BotMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.telegramRequests = Counter.builder("telegram_bot_requests_total")
                .description("Total number of Telegram updates received by bot")
                .register(meterRegistry);
        this.sentNotifications = Counter.builder("sent_notification_total")
                .description("Total number of notifications sent by bot")
                .register(meterRegistry);
    }

    public void incrementTelegramRequest() {
        telegramRequests.increment();
    }

    public void incrementCommandRequest(String command, String requestType) {
        Counter.builder("command_requests_total")
                .description("Total number of commands handled by bot")
                .tag("command", command)
                .tag("request_type", requestType)
                .register(meterRegistry)
                .increment();
    }

    public void incrementSentNotification() {
        sentNotifications.increment();
    }

    public void recordCommandDuration(String scope, String scopeType, Duration duration) {
        commandDuration(scope, scopeType).record(duration.toNanos() / 1000000.0);
    }

    public void recordCommandDuration(String scope, String scopeType, Runnable operation) {
        long started = System.nanoTime();
        try {
            operation.run();
        } finally {
            recordCommandDuration(scope, scopeType, Duration.ofNanos(System.nanoTime() - started));
        }
    }

    public <T> T recordCommandDuration(String scope, String scopeType, Callable<T> operation) {
        long started = System.nanoTime();
        try {
            return operation.call();
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        } finally {
            recordCommandDuration(scope, scopeType, Duration.ofNanos(System.nanoTime() - started));
        }
    }

    private DistributionSummary commandDuration(String scope, String scopeType) {
        return DistributionSummary.builder("command_duration_ms_total")
                .description("Bot command operation duration in milliseconds")
                .tag("scope", scope)
                .tag("scope_type", scopeType)
                .serviceLevelObjectives(DURATION_BUCKETS_MS)
                .publishPercentileHistogram()
                .register(meterRegistry);
    }
}
