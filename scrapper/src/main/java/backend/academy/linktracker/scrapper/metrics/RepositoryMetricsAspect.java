package backend.academy.linktracker.scrapper.metrics;

import java.time.Duration;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class RepositoryMetricsAspect {
    private final ScrapperMetrics metrics;

    public RepositoryMetricsAspect(ScrapperMetrics metrics) {
        this.metrics = metrics;
    }

    @Around("within(backend.academy.linktracker.scrapper.repository..*)")
    public Object recordDatabaseDuration(ProceedingJoinPoint joinPoint) throws Throwable {
        long started = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            metrics.recordRequestDuration(
                    "database",
                    scopeType(joinPoint.getSignature().getDeclaringType().getSimpleName()),
                    Duration.ofNanos(System.nanoTime() - started));
        }
    }

    private String scopeType(String repositoryName) {
        String normalized = repositoryName.toLowerCase();
        if (normalized.contains("link")) {
            return "links";
        }
        if (normalized.contains("chat")) {
            return "chats";
        }
        if (normalized.contains("tag")) {
            return "tags";
        }
        if (normalized.contains("outbox")) {
            return "outbox";
        }
        return normalized;
    }
}
