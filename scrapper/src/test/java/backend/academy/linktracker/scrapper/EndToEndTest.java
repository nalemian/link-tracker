package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * End-to-end тест взаимодействия сервисов Bot и Scrapper.
 */
class EndToEndTest extends TestContainers {

    /**
     * Регистрирует чат, добавляет ссылку и получает список ссылок.
     */
    @Test
    void registerAddLinkAndListLinks() {
        RestClient scrapperClient = RestClient.builder()
                .baseUrl("http://localhost:" + scrapper.getMappedPort(8081))
                .build();
        scrapperClient.post().uri("/tg-chat/1").retrieve().toBodilessEntity();
        scrapperClient
                .post()
                .uri("/links")
                .header("Tg-Chat-Id", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repository",
                      "tags": []
                    }
                    """)
                .retrieve()
                .toBodilessEntity();
        String response = scrapperClient
                .get()
                .uri("/links")
                .header("Tg-Chat-Id", "1")
                .retrieve()
                .body(String.class);
        assertThat(response).contains("https://github.com/test/repository");
    }

    /**
     * Регистрирует чат, добавляет ссылку, удаляет ссылку и проверяет, что список ссылок пуст.
     */
    @Test
    void addLinkAndDelete_listShouldBeEmpty() {
        RestClient scrapperClient = RestClient.builder()
                .baseUrl("http://localhost:" + scrapper.getMappedPort(8081))
                .build();
        scrapperClient.post().uri("/tg-chat/2").retrieve().toBodilessEntity();
        scrapperClient
                .post()
                .uri("/links")
                .header("Tg-Chat-Id", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repository2",
                      "tags": []
                    }
                    """)
                .retrieve()
                .toBodilessEntity();
        scrapperClient
                .method(org.springframework.http.HttpMethod.DELETE)
                .uri("/links")
                .header("Tg-Chat-Id", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repository2"
                    }
                    """)
                .retrieve()
                .toBodilessEntity();
        String response = scrapperClient
                .get()
                .uri("/links")
                .header("Tg-Chat-Id", "2")
                .retrieve()
                .body(String.class);
        assertThat(response).contains("\"size\":0");
    }
}
