package backend.academy.linktracker.bot.consumer;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.TestcontainersConfiguration;
import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.bot.service.telegram.CommandManager;
import backend.academy.linktracker.kafka.avro.LinkUpdateEvent;
import java.time.Duration;
import java.util.List;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(
        properties = {
            "app.telegram.url=http://localhost:9999/bot",
            "app.clients.scrapper.base-url=http://localhost:8081",
            "app.kafka.use-avro=true",
            "app.kafka.schema-registry-url=mock://bot-avro-listener-test",
            "spring.kafka.listener.auto-startup=true"
        })
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AvroLinkUpdateKafkaListenerTest {

    @MockitoBean
    CommandManager commandManager;

    @MockitoBean
    private MessageSender messageSender;

    @Autowired
    private KafkaTemplate<String, Object> avroKafkaTemplate;

    @Test
    void shouldConsumeAvroMessage() {
        LinkUpdateEvent event = LinkUpdateEvent.newBuilder()
                .setId(1L)
                .setUrl("https://github.com/test/repo")
                .setDescription("description")
                .setTgChatIds(List.of(1L))
                .build();
        avroKafkaTemplate.send("link-updates-avro", "1", event);
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> verify(messageSender)
                .send(eq(1L), eq("description")));
    }
}
