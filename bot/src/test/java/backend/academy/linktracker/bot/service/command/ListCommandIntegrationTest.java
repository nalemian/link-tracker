package backend.academy.linktracker.bot.service.command;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;

/**
 * Интеграционные тесты команды /list.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnableWireMock
class ListCommandIntegrationTest extends TestTelegramMethods implements WithAssertions {

    /**
     * Пользователь запрашивает список ссылок при активных подписках.
     * Тест проверяет, что бот возвращает список.
     */
    @Test
    void listWithLinks() {
        stubSendMessage();
        stubRegisterChat();
        stubUpdate("start", 1, 100, "/start");
        awaitMessages(1);
        getDecodedMessage();
        stubFor(get(urlEqualTo("/links"))
                .withHeader("Tg-Chat-Id", equalTo("100"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {"links":[{"id":1,"url":"https://github.com/test/repo","tags":[]}],"size":1}
                            """)));

        stubUpdate("list", 2, 100, "/list");
        awaitMessages(2);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("https://github.com/test/repo");
    }

    /**
     * Пользователь запрашивает список ссылок, когда подписок нет.
     * Тест проверяет, что бот сообщает об отсутствии ссылок.
     */
    @Test
    void listEmpty() {
        stubSendMessage();
        stubRegisterChat();
        stubUpdate("start2", 1, 100, "/start");
        awaitMessages(1);
        getDecodedMessage();
        stubFor(get(urlEqualTo("/links"))
                .withHeader("Tg-Chat-Id", equalTo("100"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {"links":[],"size":0}
                            """)));
        stubUpdate("list2", 2, 100, "/list");
        awaitMessages(2);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("Нет отслеживаемых ссылок");
    }

    /**
     * Пользователь запрашивает список ссылок по тегу.
     * Тест проверяет, что бот возвращает только ссылки, имеющие этот тег.
     */
    @Test
    void listByTag() {
        stubSendMessage();
        stubRegisterChat();
        stubUpdate("start", 1, 100, "/start");
        awaitMessages(1);
        getDecodedMessage();
        stubFor(get(urlEqualTo("/links"))
                .withHeader("Tg-Chat-Id", equalTo("100"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                              "links":[
                                {"id":1,"url":"https://github.com/test/repo1","tags":["work"]},
                                {"id":2,"url":"https://github.com/test/repo2","tags":["tbank"]}
                              ],
                              "size":2
                            }
                            """)));
        stubUpdate("listTag", 2, 100, "/list work");
        awaitMessages(2);
        var decoded = getDecodedMessage();
        assertThat(decoded).contains("https://github.com/test/repo1");
        assertThat(decoded).doesNotContain("https://github.com/test/repo2");
    }
}
