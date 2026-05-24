package backend.academy.linktracker.ai.configuration.properties;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai-agent")
public record AiAgentProperties(
        Kafka kafka,
        Filtering filtering,
        Summarization summarization,
        Prioritization prioritization,
        Grouping grouping) {
    public record Kafka(String rawTopic, String processedTopic, String dlqTopic, Integer partitions, Short replicas) {}

    public record Filtering(List<String> stopWords, List<String> excludedAuthors, int minLength) {}

    public record Summarization(int threshold, String mode, HuggingFace huggingFace) {}

    public record HuggingFace(String baseUrl, String token, String model, int maxTokens, double temperature) {}

    public record Prioritization(List<String> highKeywords, List<String> lowKeywords) {}

    public record Grouping(long windowMs) {}
}
