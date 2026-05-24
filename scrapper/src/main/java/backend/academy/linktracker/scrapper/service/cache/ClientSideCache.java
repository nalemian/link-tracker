package backend.academy.linktracker.scrapper.service.cache;

import backend.academy.linktracker.scrapper.configuration.properties.ValkeyProperties;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.TrackingArgs;
import io.lettuce.core.api.push.PushMessage;
import io.lettuce.core.cluster.RedisClusterClient;
import io.lettuce.core.cluster.api.StatefulRedisClusterConnection;
import io.lettuce.core.cluster.models.partitions.RedisClusterNode;
import io.lettuce.core.codec.StringCodec;
import jakarta.annotation.PreDestroy;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ClientSideCache {

    private final LocalClientCache localCache;
    private final boolean enabled;
    private StatefulRedisClusterConnection<String, String> clusterConnection;

    public ClientSideCache(LettuceConnectionFactory connectionFactory, ValkeyProperties valkeyProperties) {
        var cache = valkeyProperties.cache();
        var clientSide = cache.clientSide();
        this.enabled = cache.enabled() && clientSide.enabled();
        this.localCache = new LocalClientCache(clientSide.maxSize(), cache.ttl());
        if (enabled) {
            configure(connectionFactory);
        }
    }

    public Optional<String> get(String key) {
        if (!enabled) {
            return Optional.empty();
        }
        if (clusterConnection != null) {
            String value = localCache.get(key);
            if (value != null) {
                return Optional.of(value);
            }
            value = clusterConnection.sync().get(key);
            if (value != null) {
                localCache.put(key, value);
            }
            return Optional.ofNullable(value);
        }
        return Optional.empty();
    }

    public void put(String key, String value) {
        if (!enabled) {
            return;
        }
        localCache.put(key, value);
    }

    public void invalidate(String key) {
        localCache.evict(key);
    }

    @PreDestroy
    public void close() {
        if (clusterConnection != null) {
            clusterConnection.close();
        }
    }

    private void configure(LettuceConnectionFactory connectionFactory) {
        AbstractRedisClient nativeClient = connectionFactory.getRequiredNativeClient();
        var trackingArgs = new TrackingArgs().enabled(true).bcast().prefixes("").noloop();
        if (nativeClient instanceof RedisClusterClient clusterClient) {
            configureCluster(clusterClient, trackingArgs);
        }
    }

    private void configureCluster(RedisClusterClient clusterClient, TrackingArgs trackingArgs) {
        clusterConnection = clusterClient.connect(StringCodec.UTF8);
        clusterConnection.addListener((node, message) -> handlePushMessage(message));
        for (RedisClusterNode node : clusterConnection.getPartitions()) {
            clusterConnection.getConnection(node.getNodeId()).sync().clientTracking(trackingArgs);
        }
        log.info("Client-side caching enabled for cluster connection");
    }

    private void handlePushMessage(PushMessage message) {
        if (!"invalidate".equalsIgnoreCase(message.getType())) {
            return;
        }
        for (Object content : message.getContent(this::decode)) {
            invalidateContent(content);
        }
    }

    private void invalidateContent(Object content) {
        if (content == null) {
            localCache.clear();
            return;
        }
        if (content instanceof Collection<?> keys) {
            keys.forEach(this::invalidateContent);
            return;
        }
        localCache.evict(String.valueOf(content));
    }

    private String decode(ByteBuffer byteBuffer) {
        return StandardCharsets.UTF_8.decode(byteBuffer).toString();
    }
}
