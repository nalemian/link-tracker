package backend.academy.linktracker.scrapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpMethod.GET;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class ScrapperApiIntegrationTest {

    @Autowired
    TestRestTemplate rest;

    private HttpHeaders headers(long chatId) {
        var headers = new HttpHeaders();
        headers.add("Tg-Chat-Id", String.valueOf(chatId));
        headers.add("Content-Type", "application/json");
        return headers;
    }

    @Test
    void addAndGetLink() {
        rest.postForEntity("/tg-chat/1", null, Void.class);
        var body = """
            {"link":"https://github.com/test/repo","tags":[]}
            """;
        rest.postForEntity("/links", new HttpEntity<>(body, headers(1)), Void.class);
        var response = rest.exchange("/links", GET, new HttpEntity<>(headers(1)), String.class);
        assertThat(response.getBody()).contains("github.com/test/repo");
    }
}
