package backend.academy.linktracker.scrapper.service.cache;

import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.configuration.properties.ValkeyProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class LinkListCache {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final ValkeyProperties valkeyProperties;
    private final ClientSideCache clientSideCache;

    public Optional<ListLinksResponse> get(Long chatId) {
        if (!valkeyProperties.cache().enabled()) {
            return Optional.empty();
        }
        String key = key(chatId);
        Optional<String> clientSideHit = clientSideCache.get(key);
        String json = clientSideHit.orElseGet(() -> redisTemplate.opsForValue().get(key));
        if (json == null) {
            return Optional.empty();
        }
        if (clientSideHit.isEmpty()) {
            clientSideCache.put(key, json);
        }
        try {
            return Optional.of(objectMapper.readValue(json, ListLinksResponse.class));
        } catch (JsonProcessingException exception) {
            log.atWarn()
                    .addKeyValue("chat_id", chatId)
                    .setCause(exception)
                    .log("Failed to read links response from cache");
            invalidate(chatId);
            return Optional.empty();
        }
    }

    public void put(Long chatId, ListLinksResponse response) {
        if (!valkeyProperties.cache().enabled()) {
            return;
        }
        String key = key(chatId);
        try {
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(key, json, valkeyProperties.cache().ttl());
            clientSideCache.put(key, json);
        } catch (JsonProcessingException exception) {
            log.atWarn()
                    .addKeyValue("chat_id", chatId)
                    .setCause(exception)
                    .log("Failed to write links response to cache");
        }
    }

    public void invalidate(Long chatId) {
        if (!valkeyProperties.cache().enabled()) {
            return;
        }
        String key = key(chatId);
        redisTemplate.delete(key);
        clientSideCache.invalidate(key);
    }

    private String key(Long chatId) {
        return String.valueOf(chatId);
    }
}
