package backend.academy.linktracker.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.Priority;
import backend.academy.linktracker.ai.dto.RawLinkUpdate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UpdateProcessingServiceTest {
    private UpdateProcessingService processingService;

    @BeforeEach
    void setUp() {
        AiAgentProperties properties = new AiAgentProperties(
                new AiAgentProperties.Kafka(
                        "link.raw-updates", "link.processed-updates", "link.raw-updates.DLQ", 1, (short) 1),
                new AiAgentProperties.Filtering(List.of("spam", "ads", "promo"), List.of("test-user"), 20),
                new AiAgentProperties.Summarization(50, "stub", null),
                new AiAgentProperties.Prioritization(
                        List.of("critical", "urgent", "breaking", "security"),
                        List.of("minor", "typo", "chore", "docs")),
                new AiAgentProperties.Grouping(30000));
        processingService = new UpdateProcessingService(
                new UpdateFilter(properties),
                new TruncatingSummarizer(properties),
                new PrioritizationService(properties));
    }

    @Test
    void shouldFilterByStopWord() {
        RawLinkUpdate update = update("Update contains spam and enough useful text", "author");
        assertThat(processingService.process(update)).isEmpty();
    }

    @Test
    void shouldFilterByExcludedAuthor() {
        RawLinkUpdate update = update("This update has enough text to pass length filter", "test-user");
        assertThat(processingService.process(update)).isEmpty();
    }

    @Test
    void shouldFilterByMinLength() {
        RawLinkUpdate update = update("Too short", "author");
        assertThat(processingService.process(update)).isEmpty();
    }

    @Test
    void shouldPassValidUpdate() {
        RawLinkUpdate update = update("This update has enough text and no forbidden words", "author");
        assertThat(processingService.process(update)).hasValueSatisfying(processed -> {
            assertThat(processed.id()).isEqualTo(1L);
            assertThat(processed.description()).isEqualTo(update.getDescription());
            assertThat(processed.tgChatIds()).containsExactly(111L, 222L);
            assertThat(processed.priority().name()).isEqualTo("MEDIUM");
        });
    }

    @Test
    void shouldSummarizeLongText() {
        String text = "A".repeat(70);
        RawLinkUpdate update = update(text, "author");
        assertThat(processingService.process(update)).hasValueSatisfying(processed -> {
            assertThat(processed.description()).hasSize(53);
            assertThat(processed.description()).endsWith("...");
            assertThat(processed.description()).isNotEqualTo(text);
        });
    }

    @Test
    void shouldKeepShortTextWithoutSummarization() {
        String text = "This update is shorter than summary threshold";
        RawLinkUpdate update = update(text, "author");
        assertThat(processingService.process(update))
                .hasValueSatisfying(
                        processed -> assertThat(processed.description()).isEqualTo(text));
    }

    @Test
    void shouldPrioritizeTextBeforeSummarization() {
        String text = "A".repeat(50) + " critical security update";
        RawLinkUpdate update = update(text, "author");
        assertThat(processingService.process(update)).hasValueSatisfying(processed -> {
            assertThat(processed.description()).doesNotContain("critical");
            assertThat(processed.priority()).isEqualTo(Priority.HIGH);
        });
    }

    private RawLinkUpdate update(String description, String author) {
        return new RawLinkUpdate(1L, description, author, List.of(111L, 222L));
    }
}
