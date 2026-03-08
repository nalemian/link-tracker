package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.configuration.properties.TelegramProperties;
import org.awaitility.Awaitility;
import org.springframework.beans.factory.annotation.Autowired;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.findAll;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathTemplate;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

public abstract class TestTelegramMethods {

    @Autowired
    TelegramProperties telegramProperties;

    protected void stubUpdate(String scenario, long updateId, long chatId, String text) {

        stubFor(post(urlMatching("/bot[^/]+/getUpdates"))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .atPriority(1)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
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
                .willSetStateTo("empty"));

        stubFor(post(urlMatching("/bot[^/]+/getUpdates"))
                .inScenario(scenario)
                .whenScenarioStateIs("empty")
                .atPriority(1)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {"ok":true,"result":[]}
                            """)));
    }

    protected void stubSendMessage() {
        stubFor(post(urlMatching("/bot[^/]+/sendMessage"))
                .willReturn(aResponse().withStatus(200).withBody("{\"ok\":true}")));
    }

    protected void awaitMessages(int expectedCount) {
        Awaitility.await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(findAll(postRequestedFor(urlMatching("/bot[^/]+/sendMessage"))))
                        .hasSize(expectedCount));
    }

    protected String getDecodedMessage() {

        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(findAll(postRequestedFor(urlPathTemplate("/bot{token}/sendMessage"))
                                .withPathParam("token", equalTo(telegramProperties.getToken()))))
                        .isNotEmpty());

        var request = findAll(postRequestedFor(urlPathTemplate("/bot{token}/sendMessage"))
                        .withPathParam("token", equalTo(telegramProperties.getToken())))
                .getLast();

        return java.net.URLDecoder.decode(request.getBodyAsString(), StandardCharsets.UTF_8);
    }

    protected void stubRegisterChat() {
        stubFor(post(urlMatching("/tg-chat/\\d+")).willReturn(aResponse().withStatus(200)));
    }
}
