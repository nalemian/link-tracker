package backend.academy.linktracker.scrapper.service.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.api.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.service.kafka.KafkaUpdatePublisher;
import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class HttpUpdateSenderTest {

    @Test
    void sendsUpdateToKafkaWhenHttpTransportFails() {
        BotClient botClient = mock(BotClient.class);
        KafkaUpdatePublisher kafkaUpdatePublisher = mock(KafkaUpdatePublisher.class);
        LinkUpdate update = new LinkUpdate(1L, URI.create("https://example.com"), "description", List.of(1L));
        org.mockito.Mockito.doThrow(new RuntimeException("bot unavailable"))
                .when(botClient)
                .sendUpdate(update);
        when(kafkaUpdatePublisher.publish(update)).thenReturn(CompletableFuture.completedFuture(null));
        new HttpUpdateSender(botClient, kafkaUpdatePublisher).send(update);
        verify(kafkaUpdatePublisher).publish(update);
    }

    @Test
    void throwsHttpErrorWhenKafkaFallbackAlsoFails() {
        BotClient botClient = mock(BotClient.class);
        KafkaUpdatePublisher kafkaUpdatePublisher = mock(KafkaUpdatePublisher.class);
        LinkUpdate update = new LinkUpdate(1L, URI.create("https://example.com"), "description", List.of(1L));
        RuntimeException httpException = new RuntimeException("bot unavailable");
        RuntimeException kafkaException = new RuntimeException("kafka unavailable");
        org.mockito.Mockito.doThrow(httpException).when(botClient).sendUpdate(update);
        when(kafkaUpdatePublisher.publish(update)).thenThrow(kafkaException);
        assertThatThrownBy(() -> new HttpUpdateSender(botClient, kafkaUpdatePublisher).send(update))
                .isSameAs(httpException)
                .satisfies(exception -> assertThat(exception.getSuppressed()).contains(kafkaException));
        verify(kafkaUpdatePublisher).publish(update);
    }
}
