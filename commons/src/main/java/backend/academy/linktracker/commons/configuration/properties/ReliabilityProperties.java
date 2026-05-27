package backend.academy.linktracker.commons.configuration.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.reliability")
public record ReliabilityProperties(
        @Valid @NotNull Http http,
        @Valid @NotNull Retry retry,
        @Valid @NotNull CircuitBreaker circuitBreaker,
        @Valid @NotNull RateLimit rateLimit) {
    public record Http(@NotNull Duration timeout) {}

    public record Retry(
            @Min(1) int attempts,
            @NotNull Duration delay,
            @NotNull BackoffStrategy backoffStrategy,
            @DecimalMin(value = "1.0", inclusive = false) double exponentialMultiplier,
            @NotEmpty Set<HttpStatus> retryableStatuses) {}

    public enum BackoffStrategy {
        CONSTANT,
        EXPONENTIAL
    }

    public record CircuitBreaker(
            @Min(1) int slidingWindowSize,
            @Min(1) int minimumNumberOfCalls,
            float failureRateThreshold,
            @Min(1) int permittedCallsInHalfOpenState,
            @NotNull Duration waitDurationInOpenState) {}

    public record RateLimit(
            @Min(1) int limitForPeriod, @NotNull Duration limitRefreshPeriod) {}
}
