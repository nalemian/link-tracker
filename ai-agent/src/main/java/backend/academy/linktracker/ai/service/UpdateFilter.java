package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.RawLinkUpdate;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.springframework.stereotype.Service;

@Service
public class UpdateFilter {
    private final Set<String> stopWords;
    private final Set<String> excludedAuthors;
    private final int minLength;

    public UpdateFilter(AiAgentProperties properties) {
        AiAgentProperties.Filtering filtering = properties.filtering();
        this.stopWords = normalize(filtering.stopWords());
        this.excludedAuthors = normalize(filtering.excludedAuthors());
        this.minLength = filtering.minLength();
    }

    public boolean shouldProcess(RawLinkUpdate update) {
        if (update == null || update.getDescription() == null) {
            return false;
        }
        String normalizedDescription = update.getDescription().toLowerCase(Locale.ROOT);
        return normalizedDescription.length() >= minLength
                && containsNoStopWords(normalizedDescription)
                && isAllowedAuthor(update.getAuthor());
    }

    private boolean containsNoStopWords(String description) {
        return stopWords.stream().noneMatch(description::contains);
    }

    private boolean isAllowedAuthor(String author) {
        return author == null || !excludedAuthors.contains(author.toLowerCase(Locale.ROOT));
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
