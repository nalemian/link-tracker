package backend.academy.linktracker.bot.service.command;

import org.assertj.core.api.WithAssertions;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;

@SpringBootTest
@ActiveProfiles("test")
@EnableWireMock
class ListCommandIntegrationTest extends TestTelegramMethods implements WithAssertions {

    @Test
    void listWithLinks() {
        stubSendMessage();
        stubRegisterChat();
        stubUpdate("start", 1, 111, "/start");
        awaitMessages(1);
        getDecodedMessage();
        stubFor(get(urlEqualTo("/links"))
            .withHeader("Tg-Chat-Id", equalTo("111"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
            {"links":[{"id":1,"url":"https://github.com/test/repo","tags":[]}],"size":1}
            """)));

        stubUpdate("list", 2, 111, "/list");
        awaitMessages(2);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("github.com/test/repo");
    }

    @Test
    void listEmpty() {
        stubSendMessage();
        stubRegisterChat();
        stubUpdate("start2", 100, 111, "/start");
        awaitMessages(1);
        getDecodedMessage();
        stubFor(get(urlEqualTo("/links"))
            .withHeader("Tg-Chat-Id", equalTo("111"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
            {"links":[],"size":0}
            """)));
        stubUpdate("list2", 101, 111, "/list");
        awaitMessages(2);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("Нет отслеживаемых ссылок");
    }
}
