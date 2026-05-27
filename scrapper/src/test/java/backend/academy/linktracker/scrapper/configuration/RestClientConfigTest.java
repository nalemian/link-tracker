package backend.academy.linktracker.scrapper.configuration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties.BackoffStrategy;
import backend.academy.linktracker.scrapper.configuration.properties.ScrapperProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientException;

class RestClientConfigTest {

    @Test
    void timesOutWhenExternalServiceRespondsTooSlowly() {
        WireMockServer wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(get(urlEqualTo("/slow"))
                .willReturn(aResponse().withStatus(200).withFixedDelay(500).withBody("{}")));
        var properties = new ScrapperProperties(wireMock.baseUrl(), wireMock.baseUrl(), wireMock.baseUrl());
        var restClient =
                new RestClientConfig().githubRestClient(properties, reliabilityProperties(Duration.ofMillis(100)));
        long startedAt = System.nanoTime();
        assertThatThrownBy(() -> restClient.get().uri("/slow").retrieve().toBodilessEntity())
                .isInstanceOf(RestClientException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(500));
        wireMock.stop();
    }

    private ReliabilityProperties reliabilityProperties(Duration timeout) {
        return new ReliabilityProperties(
                new ReliabilityProperties.Http(timeout),
                new ReliabilityProperties.Retry(
                        1, Duration.ZERO, BackoffStrategy.CONSTANT, 2.0, Set.of(HttpStatus.INTERNAL_SERVER_ERROR)),
                new ReliabilityProperties.CircuitBreaker(2, 2, 50, 2, Duration.ofMillis(100)),
                new ReliabilityProperties.RateLimit(10, Duration.ofSeconds(1)));
    }
}
