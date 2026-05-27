package backend.academy.linktracker.commons.configuration;

import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import java.util.function.Supplier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

@Component
public class ReliableHttpExecutor {
    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final ReliabilityProperties properties;

    public ReliableHttpExecutor(
            RetryRegistry retryRegistry,
            CircuitBreakerRegistry circuitBreakerRegistry,
            ReliabilityProperties properties) {
        this.retryRegistry = retryRegistry;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
        this.properties = properties;
    }

    public <T> T execute(String backendName, Supplier<T> supplier) {
        Retry retry = retryRegistry.retry(backendName);
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(backendName);
        Supplier<T> attempt =
                CircuitBreaker.decorateSupplier(circuitBreaker, () -> executeWithRetryableStatus(supplier));
        return Retry.decorateSupplier(retry, attempt).get();
    }

    public static boolean isRetryable(Throwable throwable) {
        return throwable instanceof RetryableHttpStatusException;
    }

    private <T> T executeWithRetryableStatus(Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (RestClientResponseException exception) {
            if (isRetryableStatus(exception.getStatusCode())) {
                throw new RetryableHttpStatusException(exception.getStatusCode(), exception);
            }
            throw exception;
        }
    }

    private boolean isRetryableStatus(HttpStatusCode statusCode) {
        return properties.retry().retryableStatuses().stream().anyMatch(status -> status.value() == statusCode.value());
    }

    public static class RetryableHttpStatusException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public RetryableHttpStatusException(HttpStatusCode statusCode, RestClientResponseException cause) {
            super("Retryable HTTP status: " + statusCode.value(), cause);
        }
    }
}
