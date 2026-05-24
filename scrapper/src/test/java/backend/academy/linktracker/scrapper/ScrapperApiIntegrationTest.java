package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpMethod.GET;

import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Интеграционные тесты сервиса Scrapper.
 * Проверяют основные сценарии работы со ссылками.
 */
@Testcontainers
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
public class ScrapperApiIntegrationTest extends IntegrationTestContainers {

    @Autowired
    TestRestTemplate rest;

    @Autowired
    StringRedisTemplate redisTemplate;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    LinkRepository linkRepository;

    private HttpHeaders headers(long chatId) {
        var headers = new HttpHeaders();
        headers.add("Tg-Chat-Id", String.valueOf(chatId));
        headers.add("Content-Type", "application/json");
        return headers;
    }

    /**
     * Добавление и получение ссылки.
     * Проверяет, что чат регистрируется, ссылка добавляется
     * и при запросе списка она возвращается.
     */
    @Test
    void addAndGetLink() {
        var reg = rest.postForEntity("/tg-chat/1", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = """
            {"link":"https://github.com/test/repo","tags":[]}
            """;
        var add = rest.postForEntity("/list", new HttpEntity<>(body, headers(1)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        var response = rest.exchange("/list", GET, new HttpEntity<>(headers(1)), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("https://github.com/test/repo");
    }

    /**
     * Добавление и удаление ссылки.
     * Проверяет, что ссылка добавляется, потом удаляется
     * и после этого больше не возвращается в списке.
     */
    @Test
    void addDeleteGet() {
        var reg = rest.postForEntity("/tg-chat/2", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = """
            {"link":"https://github.com/test/repo","tags":[]}
            """;
        var add = rest.postForEntity("/list", new HttpEntity<>(body, headers(2)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        var del = rest.exchange("/list", HttpMethod.DELETE, new HttpEntity<>(body, headers(2)), Void.class);
        assertThat(del.getStatusCode()).isEqualTo(HttpStatus.OK);
        var response = rest.exchange("/list", HttpMethod.GET, new HttpEntity<>(headers(2)), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).doesNotContain("https://github.com/test/repo");
    }

    /**
     * Попытка удаления ссылки из несуществующего чата.
     * Проверяет, что ссылка добавляется в существующий чат,
     * удаление из несуществующего чата возвращает ошибку, и исходная ссылка остаётся в системе.
     */
    @Test
    void deleteFromUnknownChat() {
        var reg = rest.postForEntity("/tg-chat/3", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = """
            {"link":"https://github.com/test/repo","tags":[]}
            """;
        var add = rest.postForEntity("/list", new HttpEntity<>(body, headers(3)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        var del = rest.exchange("/list", HttpMethod.DELETE, new HttpEntity<>(body, headers(999)), String.class);
        assertThat(del.getStatusCode()).isNotEqualTo(HttpStatus.OK);
        var response = rest.exchange("/list", HttpMethod.GET, new HttpEntity<>(headers(3)), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("https://github.com/test/repo");
    }

    /**
     * Добавление ссылки в несуществующий чат.
     * Проверяет, что чат регистрируется, а добавление ссылки в несуществующий чат возвращает ошибку.
     */
    @Test
    void addToUnknownChat() {
        var reg = rest.postForEntity("/tg-chat/4", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = """
            {"link":"https://github.com/test/repo","tags":[]}
            """;
        var response = rest.postForEntity("/list", new HttpEntity<>(body, headers(7)), String.class);
        assertThat(response.getStatusCode()).isNotEqualTo(HttpStatus.OK);
    }

    /**
     * Работа с удалённым чатом.
     * Проверяет, что чат регистрируется, удаляется, и после этого добавить ссылку больше нельзя.
     */
    @Test
    void deleteChatAndAddLink() {
        var reg = rest.postForEntity("/tg-chat/5", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var deleteChat = rest.exchange("/tg-chat/5", HttpMethod.DELETE, null, Void.class);
        assertThat(deleteChat.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = """
            {"link":"https://github.com/test/repo","tags":[]}
            """;
        var add = rest.postForEntity("/list", new HttpEntity<>(body, headers(5)), String.class);
        assertThat(add.getStatusCode()).isNotEqualTo(HttpStatus.OK);
    }

    /**
     * Удаление несуществующего чата.
     * Проверяет, что если чат не зарегистрирован, то возвращается 404.
     */
    @Test
    void deleteNonExistingChat() {
        var response = rest.exchange("/tg-chat/6", HttpMethod.DELETE, null, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void getLinksCachesResponseJsonInValkey() throws JsonProcessingException {
        var reg = rest.postForEntity("/tg-chat/10", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = """
            {"link":"https://github.com/test/cache","tags":["java"]}
            """;
        var add = rest.postForEntity("/list", new HttpEntity<>(body, headers(10)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        var response = rest.exchange("/list", GET, new HttpEntity<>(headers(10)), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        String cachedJson = redisTemplate.opsForValue().get("10");
        assertThat(cachedJson).isNotBlank();
        var cachedResponse = objectMapper.readValue(cachedJson, ListLinksResponse.class);
        assertThat(cachedResponse.getSize()).isEqualTo(1);
        assertThat(cachedResponse.getLinks())
                .extracting(link -> link.getUrl().toString())
                .containsExactly("https://github.com/test/cache");
        assertThat(redisTemplate.getExpire("10")).isPositive();
    }

    @Test
    void getLinksRecomputesResponseAfterTtlExpires() {
        var reg = rest.postForEntity("/tg-chat/11", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var firstResponse = rest.exchange("/list", GET, new HttpEntity<>(headers(11)), String.class);
        assertThat(firstResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(firstResponse.getBody()).contains("\"size\":0");
        linkRepository.save(11L, URI.create("https://github.com/test/ttl"), List.of());
        var cachedResponse = rest.exchange("/list", GET, new HttpEntity<>(headers(11)), String.class);
        assertThat(cachedResponse.getBody()).contains("\"size\":0");
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(redisTemplate.hasKey("11")).isFalse());
        var refreshedResponse = rest.exchange("/list", GET, new HttpEntity<>(headers(11)), String.class);
        assertThat(refreshedResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(refreshedResponse.getBody()).contains("https://github.com/test/ttl");
    }

    @Test
    void addAndRemoveLinkInvalidateCachedList() {
        var reg = rest.postForEntity("/tg-chat/12", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var emptyResponse = rest.exchange("/list", GET, new HttpEntity<>(headers(12)), String.class);
        assertThat(emptyResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(redisTemplate.hasKey("12")).isTrue();
        var body = """
            {"link":"https://github.com/test/invalidation","tags":[]}
            """;
        var add = rest.postForEntity("/list", new HttpEntity<>(body, headers(12)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(redisTemplate.hasKey("12")).isFalse();
        var afterAdd = rest.exchange("/list", GET, new HttpEntity<>(headers(12)), String.class);
        assertThat(afterAdd.getBody()).contains("https://github.com/test/invalidation");
        var delete = rest.exchange("/list", HttpMethod.DELETE, new HttpEntity<>(body, headers(12)), Void.class);
        assertThat(delete.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(redisTemplate.hasKey("12")).isFalse();
        var afterDelete = rest.exchange("/list", GET, new HttpEntity<>(headers(12)), String.class);
        assertThat(afterDelete.getBody()).doesNotContain("https://github.com/test/invalidation");
    }

    @Test
    void trackingRefreshesCachedResponse() {
        var reg = rest.postForEntity("/tg-chat/13", null, Void.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.OK);
        var firstResponse = rest.exchange("/list", GET, new HttpEntity<>(headers(13)), String.class);
        assertThat(firstResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(firstResponse.getBody()).contains("\"size\":0");
        redisTemplate.opsForValue().set("13", """
                        {"links":[{"id":999,"url":"https://github.com/test/tracking","tags":[]}],"size":1}
                        """, Duration.ofSeconds(10));
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            var refreshedResponse = rest.exchange("/list", GET, new HttpEntity<>(headers(13)), String.class);
            assertThat(refreshedResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(refreshedResponse.getBody()).contains("https://github.com/test/tracking");
        });
    }
}
