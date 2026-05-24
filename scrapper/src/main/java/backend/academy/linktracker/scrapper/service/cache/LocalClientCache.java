package backend.academy.linktracker.scrapper.service.cache;

import io.lettuce.core.support.caching.CacheAccessor;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

final class LocalClientCache implements CacheAccessor<String, String> {

    private final Map<String, Value> cache;
    private final Duration ttl;
    private final Clock clock;

    LocalClientCache(int maxSize, Duration ttl) {
        this(maxSize, ttl, Clock.systemUTC());
    }

    LocalClientCache(int maxSize, Duration ttl, Clock clock) {
        this.ttl = ttl;
        this.clock = clock;
        this.cache = new LinkedHashMap<>(maxSize, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Value> eldest) {
                return size() > maxSize;
            }
        };
    }

    @Override
    public String get(String key) {
        synchronized (cache) {
            Value value = cache.get(key);
            if (value == null) {
                return null;
            }
            if (value.isExpired(clock.millis())) {
                cache.remove(key);
                return null;
            }
            return value.content();
        }
    }

    @Override
    public void put(String key, String value) {
        synchronized (cache) {
            cache.put(key, new Value(value, clock.millis() + ttl.toMillis()));
        }
    }

    @Override
    public void evict(String key) {
        synchronized (cache) {
            cache.remove(key);
        }
    }

    public void clear() {
        synchronized (cache) {
            cache.clear();
        }
    }

    private record Value(String content, long expiresAtMillis) {

        boolean isExpired(long nowMillis) {
            return nowMillis >= expiresAtMillis;
        }
    }
}
