package backend.academy.linktracker.scrapper.client.github;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class GitHubClientTest {
    /**
     * Проверяет, что клиент правильно обрабатывает ответ GitHub API и извлекает данные Issue
     */
    @Test
    void parseGithubIssue() {
        WireMockServer wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(get(urlMatching("/repos/.*/issues.*"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        [
                          {
                            "title": "Test issue",
                            "body": "Test body",
                            "created_at": "2026-04-03T12:00:00Z",
                            "user": { "login": "test-user" }
                          }
                        ]
                    """)));
        RestClient restClient = RestClient.builder().baseUrl(wireMock.baseUrl()).build();
        GitHubClient client = new GitHubClient(restClient);
        var result = client.getLatestIssue("owner", "repo");
        assertThat(result.title()).isEqualTo("Test issue");
        assertThat(result.user().login()).isEqualTo("test-user");
        wireMock.stop();
    }

    /**
     * Проверяет поведение клиента при недоступности внешнего API
     */
    @Test
    void handleGithubApiFailure() {
        WireMockServer wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(
                get(urlMatching("/repos/.*/issues.*")).willReturn(aResponse().withStatus(500)));
        RestClient restClient = RestClient.builder().baseUrl(wireMock.baseUrl()).build();
        GitHubClient client = new GitHubClient(restClient);
        assertThatThrownBy(() -> client.getLatestIssue("owner", "repo")).isInstanceOf(Exception.class);
        wireMock.stop();
    }
}
