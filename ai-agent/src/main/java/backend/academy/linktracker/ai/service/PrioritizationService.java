package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.Priority;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.springframework.stereotype.Service;

@Service
public class PrioritizationService {
    private final Set<String> highKeywords;
    private final Set<String> lowKeywords;

    public PrioritizationService(AiAgentProperties properties) {
        AiAgentProperties.Prioritization prioritization = properties.prioritization();
        this.highKeywords = prioritization == null ? Set.of() : normalize(prioritization.highKeywords());
        this.lowKeywords = prioritization == null ? Set.of() : normalize(prioritization.lowKeywords());
    }

    public Priority prioritize(String text) {
        if (text == null || text.isBlank()) {
            return Priority.MEDIUM;
        }
        String normalizedText = text.toLowerCase(Locale.ROOT);
        if (containsAny(normalizedText, highKeywords)) {
            return Priority.HIGH;
        }
        if (containsAny(normalizedText, lowKeywords)) {
            return Priority.LOW;
        }
        return Priority.MEDIUM;
    }

    private boolean containsAny(String text, Set<String> keywords) {
        return keywords.stream().anyMatch(text::contains);
    }

    private Set<String> normalize(Iterable<String> values) {
        if (values == null) {
            return Set.of();
        }
        return StreamSupport.stream(values.spliterator(), false)
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
