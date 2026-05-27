package backend.academy.linktracker.commons.configuration;

import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties.BackoffStrategy;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig.SlidingWindowType;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReliabilityConfig {
    @Bean
    public RetryRegistry retryRegistry(ReliabilityProperties properties) {
        var retry = properties.retry();
        var config = RetryConfig.custom()
                .maxAttempts(retry.attempts())
                .intervalFunction(intervalFunction(retry))
                .retryOnException(ReliableHttpExecutor::isRetryable)
                .build();
        return RetryRegistry.of(config);
    }

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry(ReliabilityProperties properties) {
        var circuitBreaker = properties.circuitBreaker();
        var config = CircuitBreakerConfig.custom()
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(circuitBreaker.slidingWindowSize())
                .minimumNumberOfCalls(circuitBreaker.minimumNumberOfCalls())
                .failureRateThreshold(circuitBreaker.failureRateThreshold())
                .permittedNumberOfCallsInHalfOpenState(circuitBreaker.permittedCallsInHalfOpenState())
                .waitDurationInOpenState(circuitBreaker.waitDurationInOpenState())
                .build();
        return CircuitBreakerRegistry.of(config);
    }

    private IntervalFunction intervalFunction(ReliabilityProperties.Retry retry) {
        if (retry.backoffStrategy() == BackoffStrategy.EXPONENTIAL) {
            return IntervalFunction.ofExponentialBackoff(retry.delay(), retry.exponentialMultiplier());
        }
        return IntervalFunction.of(retry.delay());
    }
}
