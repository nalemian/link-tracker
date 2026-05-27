package backend.academy.linktracker.scrapper;

import backend.academy.linktracker.commons.configuration.ReliableHttpExecutor;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties.BackoffStrategy;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig.SlidingWindowType;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.time.Duration;
import java.util.Set;
import org.springframework.http.HttpStatus;

public final class TestReliabilitySupport {
    private TestReliabilitySupport() {}

    public static ReliableHttpExecutor httpExecutor(Duration retryDelay, int attempts) {
        ReliabilityProperties properties = new ReliabilityProperties(
                new ReliabilityProperties.Http(Duration.ofMillis(300)),
                new ReliabilityProperties.Retry(
                        attempts,
                        retryDelay,
                        BackoffStrategy.CONSTANT,
                        2.0,
                        Set.of(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                HttpStatus.BAD_GATEWAY,
                                HttpStatus.SERVICE_UNAVAILABLE,
                                HttpStatus.GATEWAY_TIMEOUT)),
                new ReliabilityProperties.CircuitBreaker(4, 4, 50, 2, Duration.ofMillis(200)),
                new ReliabilityProperties.RateLimit(100, Duration.ofSeconds(1)));
        var retryConfig = RetryConfig.custom()
                .maxAttempts(properties.retry().attempts())
                .waitDuration(properties.retry().delay())
                .retryOnException(ReliableHttpExecutor::isRetryable)
                .build();
        var circuitBreakerConfig = CircuitBreakerConfig.custom()
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(properties.circuitBreaker().slidingWindowSize())
                .minimumNumberOfCalls(properties.circuitBreaker().minimumNumberOfCalls())
                .failureRateThreshold(properties.circuitBreaker().failureRateThreshold())
                .permittedNumberOfCallsInHalfOpenState(
                        properties.circuitBreaker().permittedCallsInHalfOpenState())
                .waitDurationInOpenState(properties.circuitBreaker().waitDurationInOpenState())
                .build();
        return new ReliableHttpExecutor(
                RetryRegistry.of(retryConfig), CircuitBreakerRegistry.of(circuitBreakerConfig), properties);
    }
}
