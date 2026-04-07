package backend.academy.linktracker.bot;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.findAll;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathTemplate;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.bot.configuration.properties.TelegramProperties;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@EnableWireMock
class TelegramBotIntegrationTest implements WithAssertions {

    @Autowired
    TelegramProperties telegramProperties;

    private void stubUpdate(String scenario, long updateId, long chatId, String text) {
        stubFor(post(urlMatching("/bot[^/]+/getUpdates"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .atPriority(1)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                            {
                              "ok": true,
                              "result": [
                                {
                                  "update_id": %d,
                                  "message": {
                                    "message_id": 1,
                                    "chat": { "id": %d, "type": "private" },
                                    "text": "%s"
                                  }
                                }
                              ]
                            }
                            """.formatted(updateId, chatId, text)))
                .willSetStateTo("Processed"));

        stubFor(post(urlMatching("/bot[^/]+/getUpdates"))
                .atPriority(1)
                .inScenario(scenario)
                .whenScenarioStateIs("Processed")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                            { "ok": true, "result": [] }
                            """)));
    }

    private void stubSendMessage() {
        stubFor(post(urlMatching("/bot[^/]+/sendMessage"))
                .willReturn(aResponse().withStatus(200).withBody("{\"ok\":true,\"result\":{}}")));
    }

    private String getDecodedMessage() {
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(findAll(postRequestedFor(urlPathTemplate("/bot{token}/sendMessage"))
                                .withPathParam("token", equalTo(telegramProperties.getToken()))))
                        .hasSize(1));

        var request = findAll(postRequestedFor(urlPathTemplate("/bot{token}/sendMessage"))
                        .withPathParam("token", equalTo(telegramProperties.getToken())))
                .getFirst();

        return java.net.URLDecoder.decode(request.getBodyAsString(), StandardCharsets.UTF_8);
    }

    @Test
    void startCommandReturnsGreetings() {
        stubFor(post(urlMatching("/tg-chat/\\d+")).willReturn(aResponse().withStatus(200)));
        stubUpdate("Start Command", 1, 111, "/start");
        stubSendMessage();
        var decoded = getDecodedMessage();
        assertThat(decoded)
                .contains("chat_id=111")
                .contains("text=Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.");
    }

    @Test
    void helpCommandReturnsActionList() {
        stubUpdate("Help Command", 100, 222, "/help");
        stubSendMessage();

        var decoded = getDecodedMessage();
        assertThat(decoded)
                .contains("chat_id=222")
                .contains("text=Доступные команды:")
                .contains("/help - список команд")
                .contains("/start - начать пользование")
                .contains("/cancel - прервать текущий процесс")
                .contains("/list - показать список отслеживаемых ссылок (можно фильтровать по тегу: /list <tag>)")
                .contains("/track - начать отслеживание ссылки")
                .contains("/untrack - убрать отслеживание ссылки (/untrack <url>)");
    }

    @Test
    void unknownCommandReturnsErrorMessage() {
        stubUpdate("Unknown Command", 200, 333, "/unknown");
        stubSendMessage();

        var decoded = getDecodedMessage();
        assertThat(decoded)
                .contains("chat_id=333")
                .contains("text=Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных"
                        + " команд.");
    }
}
