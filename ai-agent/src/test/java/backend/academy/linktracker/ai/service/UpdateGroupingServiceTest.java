package backend.academy.linktracker.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.Priority;
import backend.academy.linktracker.ai.dto.ProcessedLinkUpdate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.TaskScheduler;

class UpdateGroupingServiceTest {
    private final ArgumentCaptor<Runnable> taskCaptor = ArgumentCaptor.forClass(Runnable.class);
    private InMemoryPublisher publisher;
    private UpdateGroupingService groupingService;

    @BeforeEach
    void setUp() {
        TaskScheduler taskScheduler = mock(TaskScheduler.class);
        ScheduledFuture<?> scheduledFuture = mock(ScheduledFuture.class);
        doReturn(scheduledFuture).when(taskScheduler).schedule(taskCaptor.capture(), any(Instant.class));
        publisher = new InMemoryPublisher();
        groupingService = new UpdateGroupingService(properties(), taskScheduler, publisher);
    }

    @Test
    void shouldGroupSeveralUpdates() {
        groupingService.submit(new ProcessedLinkUpdate(1L, "minor docs update", List.of(111L), Priority.LOW), null);
        groupingService.submit(new ProcessedLinkUpdate(2L, "critical bug fix", List.of(111L), Priority.HIGH), null);
        taskCaptor.getValue().run();
        assertThat(publisher.published()).singleElement().satisfies(update -> {
            assertThat(update.id()).isEqualTo(1L);
            assertThat(update.tgChatIds()).containsExactly(111L);
            assertThat(update.priority()).isEqualTo(Priority.HIGH);
            assertThat(update.description()).isEqualTo("""
                    1. minor docs update
                    2. critical bug fix""");
        });
    }

    @Test
    void shouldPublishSingleUpdateWithoutGrouping() {
        groupingService.submit(new ProcessedLinkUpdate(1L, "regular update", List.of(111L), Priority.MEDIUM), null);
        taskCaptor.getValue().run();
        assertThat(publisher.published()).singleElement().satisfies(update -> {
            assertThat(update.id()).isEqualTo(1L);
            assertThat(update.description()).isEqualTo("regular update");
            assertThat(update.tgChatIds()).containsExactly(111L);
            assertThat(update.priority()).isEqualTo(Priority.MEDIUM);
        });
    }

    private AiAgentProperties properties() {
        return new AiAgentProperties(
                new AiAgentProperties.Kafka("raw", "processed", "dlq", 1, (short) 1),
                new AiAgentProperties.Filtering(List.of(), List.of(), 1),
                new AiAgentProperties.Summarization(50, "stub", null),
                new AiAgentProperties.Prioritization(List.of("critical"), List.of("minor")),
                new AiAgentProperties.Grouping(100));
    }

    private static class InMemoryPublisher implements ProcessedUpdatePublisher {
        private final List<ProcessedLinkUpdate> published = new ArrayList<>();

        @Override
        public void publish(ProcessedLinkUpdate update, byte[] eventIdHeader) {
            published.add(update);
        }

        private List<ProcessedLinkUpdate> published() {
            return published;
        }
    }
}
