package backend.academy.linktracker.scrapper.api;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.commons.api.IpRateLimiter;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties.BackoffStrategy;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class IpRateLimiterTest {

    @Test
    void returnsTooManyRequestsWhenLimitIsExceeded() throws Exception {
        IpRateLimiter filter = new IpRateLimiter(new ReliabilityProperties(
                new ReliabilityProperties.Http(Duration.ofMillis(100)),
                new ReliabilityProperties.Retry(
                        1, Duration.ZERO, BackoffStrategy.CONSTANT, 2.0, Set.of(HttpStatus.INTERNAL_SERVER_ERROR)),
                new ReliabilityProperties.CircuitBreaker(2, 2, 50, 2, Duration.ofMillis(100)),
                new ReliabilityProperties.RateLimit(1, Duration.ofSeconds(1))));
        MockHttpServletRequest firstRequest = request();
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(firstRequest, firstResponse, new MockFilterChain());
        MockHttpServletRequest secondRequest = request();
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(secondRequest, secondResponse, new MockFilterChain());
        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(429);
    }

    @Test
    void skipsActuatorMetricsEndpoint() throws Exception {
        IpRateLimiter filter = new IpRateLimiter(new ReliabilityProperties(
                new ReliabilityProperties.Http(Duration.ofMillis(100)),
                new ReliabilityProperties.Retry(
                        1, Duration.ZERO, BackoffStrategy.CONSTANT, 2.0, Set.of(HttpStatus.INTERNAL_SERVER_ERROR)),
                new ReliabilityProperties.CircuitBreaker(2, 2, 50, 2, Duration.ofMillis(100)),
                new ReliabilityProperties.RateLimit(1, Duration.ofSeconds(1))));
        MockHttpServletRequest firstRequest = request("/metrics");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(firstRequest, firstResponse, new MockFilterChain());
        MockHttpServletRequest secondRequest = request("/metrics");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(secondRequest, secondResponse, new MockFilterChain());
        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(200);
    }

    private MockHttpServletRequest request() {
        return request("/list");
    }

    private MockHttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setRemoteAddr("192.0.2.1");
        return request;
    }
}
