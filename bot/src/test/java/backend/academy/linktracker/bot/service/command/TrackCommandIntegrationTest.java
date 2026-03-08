package backend.academy.linktracker.bot.service.command;

import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

@SpringBootTest
@ActiveProfiles("test")
@EnableWireMock
class TrackCommandIntegrationTest extends TestTelegramMethods implements WithAssertions {

    @Test
    void trackValidLinkFlow() {
        stubSendMessage();
        stubUpdate("track", 1, 111, "/track");
        awaitMessages(1);
        getDecodedMessage();
        stubUpdate("trackLink", 2, 111, "https://github.com/user/repo");
        awaitMessages(2);
        getDecodedMessage();
        stubFor(post(urlEqualTo("/links")).willReturn(aResponse().withStatus(200)));

        stubUpdate("trackTag", 3, 111, "-");
        awaitMessages(3);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("добавлена");
    }

    @Test
    void trackInvalidLink() {
        stubSendMessage();
        stubUpdate("track2", 1, 111, "/track");
        awaitMessages(1);
        getDecodedMessage();
        stubUpdate("trackLink2", 2, 111, "tbank://github.com/user/repo");
        awaitMessages(2);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("Некорректная ссылка");
    }

    @Test
    void trackAlreadyTracked() {
        stubSendMessage();
        stubUpdate("track3", 1, 111, "/track");
        awaitMessages(1);
        getDecodedMessage();
        stubUpdate("trackLink3", 2, 111, "https://github.com/user/repo");
        awaitMessages(2);
        getDecodedMessage();
        stubFor(post(urlEqualTo("/links")).willReturn(aResponse().withStatus(409)));
        stubUpdate("trackTag3", 3, 111, "-");
        awaitMessages(3);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("уже отслеживается");
    }
}
