package backend.academy.linktracker.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.Priority;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PrioritizationServiceTest {
    private PrioritizationService prioritizationService;

    @BeforeEach
    void setUp() {
        prioritizationService = new PrioritizationService(properties());
    }

    @Test
    void shouldReturnHighForHighKeyword() {
        assertThat(prioritizationService.prioritize("critical bug fix")).isEqualTo(Priority.HIGH);
    }

    @Test
    void shouldReturnMediumWithoutKeywords() {
        assertThat(prioritizationService.prioritize("regular update")).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void shouldReturnLowForLowKeyword() {
        assertThat(prioritizationService.prioritize("fix typo in readme")).isEqualTo(Priority.LOW);
    }

    private AiAgentProperties properties() {
        return new AiAgentProperties(
                new AiAgentProperties.Kafka("raw", "processed", "dlq", 1, (short) 1),
                new AiAgentProperties.Filtering(List.of(), List.of(), 1),
                new AiAgentProperties.Summarization(50, "stub", null),
                new AiAgentProperties.Prioritization(
                        List.of("critical", "urgent", "breaking", "security"),
                        List.of("minor", "typo", "chore", "docs")),
                new AiAgentProperties.Grouping(30000));
    }
}
