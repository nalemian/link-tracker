package backend.academy.linktracker.scrapper.client.github;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.TestReliabilitySupport;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Duration;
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
        GitHubClient client = new GitHubClient(restClient, TestReliabilitySupport.httpExecutor(Duration.ZERO, 1));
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
        GitHubClient client = new GitHubClient(restClient, TestReliabilitySupport.httpExecutor(Duration.ZERO, 1));
        assertThatThrownBy(() -> client.getLatestIssue("owner", "repo")).isInstanceOf(Exception.class);
        wireMock.stop();
    }

    @Test
    void retriesAndReturnsSuccessfulResponse() {
        WireMockServer wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(get(urlMatching("/repos/.*/issues.*"))
                .inScenario("retry")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("second failure"));
        wireMock.stubFor(get(urlMatching("/repos/.*/issues.*"))
                .inScenario("retry")
                .whenScenarioStateIs("second failure")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("success"));
        wireMock.stubFor(get(urlMatching("/repos/.*/issues.*"))
                .inScenario("retry")
                .whenScenarioStateIs("success")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        [
                          {
                            "title": "Retried issue",
                            "body": "Test body",
                            "created_at": "2026-04-03T12:00:00Z",
                            "user": { "login": "retry-user" }
                          }
                        ]
                    """)));
        RestClient restClient = RestClient.builder().baseUrl(wireMock.baseUrl()).build();
        GitHubClient client =
                new GitHubClient(restClient, TestReliabilitySupport.httpExecutor(Duration.ofMillis(10), 3));
        var result = client.getLatestIssue("owner", "repo");
        assertThat(result.title()).isEqualTo("Retried issue");
        wireMock.verify(3, getRequestedFor(urlMatching("/repos/.*/issues.*")));
        wireMock.stop();
    }

    @Test
    void doesNotRetryWhenNonRetryableCode() {
        WireMockServer wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(
                get(urlMatching("/repos/.*/issues.*")).willReturn(aResponse().withStatus(400)));
        RestClient restClient = RestClient.builder().baseUrl(wireMock.baseUrl()).build();
        GitHubClient client = new GitHubClient(restClient, TestReliabilitySupport.httpExecutor(Duration.ZERO, 3));
        assertThatThrownBy(() -> client.getLatestIssue("owner", "repo")).isInstanceOf(Exception.class);
        wireMock.verify(1, getRequestedFor(urlMatching("/repos/.*/issues.*")));
        wireMock.stop();
    }

    @Test
    void waitsBackoffBetweenRetries() {
        WireMockServer wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(get(urlMatching("/repos/.*/issues.*"))
                .inScenario("constant backoff")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("second failure"));
        wireMock.stubFor(get(urlMatching("/repos/.*/issues.*"))
                .inScenario("constant backoff")
                .whenScenarioStateIs("second failure")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("success"));
        wireMock.stubFor(get(urlMatching("/repos/.*/issues.*"))
                .inScenario("constant backoff")
                .whenScenarioStateIs("success")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        [
                          {
                            "title": "Retried issue",
                            "body": "Test body",
                            "created_at": "2026-04-03T12:00:00Z",
                            "user": { "login": "retry-user" }
                          }
                        ]
                    """)));
        Duration delay = Duration.ofMillis(100);
        RestClient restClient = RestClient.builder().baseUrl(wireMock.baseUrl()).build();
        GitHubClient client = new GitHubClient(restClient, TestReliabilitySupport.httpExecutor(delay, 3));
        long startedAt = System.nanoTime();
        client.getLatestIssue("owner", "repo");
        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
        assertThat(elapsed).isGreaterThanOrEqualTo(delay.multipliedBy(2));
        wireMock.verify(3, getRequestedFor(urlMatching("/repos/.*/issues.*")));
        wireMock.stop();
    }
}
