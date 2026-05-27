package backend.academy.linktracker.scrapper.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.commons.configuration.ReliabilityConfig;
import backend.academy.linktracker.commons.configuration.ReliableHttpExecutor;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties.BackoffStrategy;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig.SlidingWindowType;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.functions.Either;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ReliableHttpExecutorTest {

    @Test
    void usesConstantBackoff() {
        Duration delay = Duration.ofMillis(123);
        ReliabilityProperties properties = new ReliabilityProperties(
                new ReliabilityProperties.Http(Duration.ofMillis(100)),
                new ReliabilityProperties.Retry(
                        3, delay, BackoffStrategy.CONSTANT, 2.0, Set.of(HttpStatus.INTERNAL_SERVER_ERROR)),
                new ReliabilityProperties.CircuitBreaker(2, 2, 50, 2, Duration.ofMillis(100)),
                new ReliabilityProperties.RateLimit(10, Duration.ofSeconds(1)));
        var retryConfig = new ReliabilityConfig()
                .retryRegistry(properties)
                .retry("github")
                .getRetryConfig();
        assertThat(retryConfig.getIntervalBiFunction().apply(1, Either.left(new RuntimeException())))
                .isEqualTo(delay.toMillis());
        assertThat(retryConfig.getIntervalBiFunction().apply(2, Either.left(new RuntimeException())))
                .isEqualTo(delay.toMillis());
    }

    @Test
    void opensCircuitBreaker() {
        CircuitBreakerRegistry circuitBreakers = circuitBreakers();
        ReliableHttpExecutor executor = executor(circuitBreakers);
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> executor.execute("github", () -> fail(calls)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> executor.execute("github", () -> fail(calls)))
                .isInstanceOf(IllegalStateException.class);
        CircuitBreaker circuitBreaker = circuitBreakers.circuitBreaker("github");
        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        long startedAt = System.nanoTime();
        assertThatThrownBy(() -> executor.execute("github", () -> fail(calls)))
                .isInstanceOf(CallNotPermittedException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(50));
        assertThat(calls).hasValue(2);
    }

    @Test
    void closesCircuitBreakerAfterHalfOpen() {
        CircuitBreakerRegistry circuitBreakers = circuitBreakers();
        ReliableHttpExecutor executor = executor(circuitBreakers);
        assertThatThrownBy(() -> executor.execute("github", () -> fail(new AtomicInteger())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> executor.execute("github", () -> fail(new AtomicInteger())))
                .isInstanceOf(IllegalStateException.class);
        await().atMost(Duration.ofSeconds(1)).untilAsserted(() -> assertThat(executor.execute("github", () -> "ok"))
                .isEqualTo("ok"));
        assertThat(executor.execute("github", () -> "ok")).isEqualTo("ok");
        assertThat(circuitBreakers.circuitBreaker("github").getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void reopensCircuitBreakerAfterFailedHalfOpen() {
        CircuitBreakerRegistry circuitBreakers = circuitBreakers();
        ReliableHttpExecutor executor = executor(circuitBreakers);
        assertThatThrownBy(() -> executor.execute("github", () -> fail(new AtomicInteger())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> executor.execute("github", () -> fail(new AtomicInteger())))
                .isInstanceOf(IllegalStateException.class);
        await().atMost(Duration.ofSeconds(1)).untilAsserted(() -> assertThatThrownBy(
                        () -> executor.execute("github", () -> fail(new AtomicInteger())))
                .isInstanceOf(IllegalStateException.class));
        assertThat(executor.execute("github", () -> "half-open success")).isEqualTo("half-open success");
        assertThat(circuitBreakers.circuitBreaker("github").getState()).isEqualTo(CircuitBreaker.State.OPEN);
    }

    @Test
    void usesExponentialBackoff() {
        Duration delay = Duration.ofMillis(100);
        ReliabilityProperties properties = new ReliabilityProperties(
                new ReliabilityProperties.Http(Duration.ofMillis(100)),
                new ReliabilityProperties.Retry(
                        3, delay, BackoffStrategy.EXPONENTIAL, 2.0, Set.of(HttpStatus.INTERNAL_SERVER_ERROR)),
                new ReliabilityProperties.CircuitBreaker(2, 2, 50, 2, Duration.ofMillis(100)),
                new ReliabilityProperties.RateLimit(10, Duration.ofSeconds(1)));
        var retryConfig = new ReliabilityConfig()
                .retryRegistry(properties)
                .retry("github")
                .getRetryConfig();
        assertThat(retryConfig.getIntervalBiFunction().apply(1, Either.left(new RuntimeException())))
                .isEqualTo(100);
        assertThat(retryConfig.getIntervalBiFunction().apply(2, Either.left(new RuntimeException())))
                .isEqualTo(200);
    }

    private String fail(AtomicInteger calls) {
        calls.incrementAndGet();
        throw new IllegalStateException("backend failed");
    }

    private ReliableHttpExecutor executor(CircuitBreakerRegistry circuitBreakers) {
        ReliabilityProperties properties = new ReliabilityProperties(
                new ReliabilityProperties.Http(Duration.ofMillis(100)),
                new ReliabilityProperties.Retry(
                        1, Duration.ZERO, BackoffStrategy.CONSTANT, 2.0, Set.of(HttpStatus.INTERNAL_SERVER_ERROR)),
                new ReliabilityProperties.CircuitBreaker(2, 2, 50, 2, Duration.ofMillis(100)),
                new ReliabilityProperties.RateLimit(10, Duration.ofSeconds(1)));
        RetryConfig retryConfig = RetryConfig.custom()
                .maxAttempts(properties.retry().attempts())
                .waitDuration(properties.retry().delay())
                .retryOnException(ReliableHttpExecutor::isRetryable)
                .build();
        return new ReliableHttpExecutor(RetryRegistry.of(retryConfig), circuitBreakers, properties);
    }

    private CircuitBreakerRegistry circuitBreakers() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(2)
                .minimumNumberOfCalls(2)
                .failureRateThreshold(50)
                .permittedNumberOfCallsInHalfOpenState(2)
                .waitDurationInOpenState(Duration.ofMillis(100))
                .build();
        return CircuitBreakerRegistry.of(config);
    }
}
