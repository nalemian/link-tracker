package backend.academy.linktracker.commons.api;

import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class IpRateLimiter extends OncePerRequestFilter {
    private static final Duration NO_WAIT = Duration.ZERO;

    private final RateLimiterConfig rateLimiterConfig;
    private final ConcurrentMap<String, RateLimiter> rateLimiters = new ConcurrentHashMap<>();

    public IpRateLimiter(ReliabilityProperties properties) {
        var rateLimit = properties.rateLimit();
        this.rateLimiterConfig = RateLimiterConfig.custom()
                .limitForPeriod(rateLimit.limitForPeriod())
                .limitRefreshPeriod(rateLimit.limitRefreshPeriod())
                .timeoutDuration(NO_WAIT)
                .build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String clientIp = clientIp(request);
        RateLimiter rateLimiter = rateLimiters.computeIfAbsent(clientIp, ip -> RateLimiter.of(ip, rateLimiterConfig));
        if (!rateLimiter.acquirePermission()) {
            response.sendError(HttpStatus.TOO_MANY_REQUESTS.value(), "Too many requests");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
