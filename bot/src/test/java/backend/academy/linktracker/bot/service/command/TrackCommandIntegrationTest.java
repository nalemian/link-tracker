package backend.academy.linktracker.bot.service.command;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;

import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;

/**
 * Интеграционные тесты команды /track.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnableWireMock
class TrackCommandIntegrationTest extends TestTelegramMethods implements WithAssertions {

    /**
     * Пользователь отправляет корректную ссылку.
     * Тест проверяет, что ссылка принимается, сохраняется,
     * и бот пишет о её добавлении.
     */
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
        verify(postRequestedFor(urlEqualTo("/links")));
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("Ссылка добавлена.");
    }

    /**
     * Пользователь отправляет некорректную ссылку.
     * Тест проверяет, что бот пишет об ошибке.
     */
    @Test
    void trackInvalidLink() {
        stubSendMessage();
        stubUpdate("track2", 1, 111, "/track");
        awaitMessages(1);
        getDecodedMessage();
        stubUpdate("trackLink2", 2, 111, "tbank://github.com/user/repo");
        awaitMessages(2);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("Некорректная ссылка, отправьте ссылку в формате http:// или https://");
    }

    /**
     * Пользователь отправляет ссылку, которая уже отслеживается.
     * Тест проверяет, что бот сообщает об этом.
     */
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
        assertThat(decoded).contains("Эта ссылка уже отслеживается.");
    }
}
