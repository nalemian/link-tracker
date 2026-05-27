package backend.academy.linktracker.scrapper.client.stackoverflow;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.TestReliabilitySupport;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class StackOverflowClientTest {
    /**
     * Проверяет, что клиент правильно обрабатывает ответ StackOverflow API и извлекает данные
     */
    @Test
    void parseStackoverflowAnswer() {
        WireMockServer wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(get(urlMatching("/questions/.*/answers.*"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        {
                          "items": [
                            {
                              "body": "Test answer",
                              "creation_date": 1712145600,
                              "last_activity_date": 1712145600,
                              "owner": { "display_name": "user" }
                            }
                          ]
                        }
                    """)));

        RestClient restClient = RestClient.builder().baseUrl(wireMock.baseUrl()).build();
        StackOverflowClient client =
                new StackOverflowClient(restClient, TestReliabilitySupport.httpExecutor(Duration.ZERO, 1));
        var result = client.getLatestAnswer(123);
        assertThat(result.body()).isEqualTo("Test answer");
        wireMock.stop();
    }
}
