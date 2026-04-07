package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpMethod.GET;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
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
public class ScrapperApiIntegrationTest extends PostgresContainer {

    @Autowired
    TestRestTemplate rest;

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
        var add = rest.postForEntity("/links", new HttpEntity<>(body, headers(1)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        var response = rest.exchange("/links", GET, new HttpEntity<>(headers(1)), String.class);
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
        var add = rest.postForEntity("/links", new HttpEntity<>(body, headers(2)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        var del = rest.exchange("/links", HttpMethod.DELETE, new HttpEntity<>(body, headers(2)), Void.class);
        assertThat(del.getStatusCode()).isEqualTo(HttpStatus.OK);
        var response = rest.exchange("/links", HttpMethod.GET, new HttpEntity<>(headers(2)), String.class);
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
        var add = rest.postForEntity("/links", new HttpEntity<>(body, headers(3)), Void.class);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.OK);
        var del = rest.exchange("/links", HttpMethod.DELETE, new HttpEntity<>(body, headers(999)), String.class);
        assertThat(del.getStatusCode()).isNotEqualTo(HttpStatus.OK);
        var response = rest.exchange("/links", HttpMethod.GET, new HttpEntity<>(headers(3)), String.class);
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
        var response = rest.postForEntity("/links", new HttpEntity<>(body, headers(7)), String.class);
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
        var add = rest.postForEntity("/links", new HttpEntity<>(body, headers(5)), String.class);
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
}
