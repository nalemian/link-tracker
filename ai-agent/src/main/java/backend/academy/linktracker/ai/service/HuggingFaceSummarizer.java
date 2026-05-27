package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@ConditionalOnProperty(name = "ai-agent.summarization.mode", havingValue = "huggingface")
public class HuggingFaceSummarizer implements Summarizer {
    private static final String PROMPT = "Summarize the following update in 2-3 sentences:\n\n";

    private final int threshold;
    private final AiAgentProperties.HuggingFace properties;
    private final RestClient restClient;

    public HuggingFaceSummarizer(
            AiAgentProperties properties, @Qualifier("huggingFaceRestClient") RestClient restClient) {
        this.threshold = properties.summarization().threshold();
        this.properties = properties.summarization().huggingFace();
        this.restClient = restClient;
    }

    @Override
    public String summarize(String text) {
        if (text == null || text.length() <= threshold) {
            return text;
        }
        ChatCompletionResponse response = restClient
                .post()
                .uri("/v1/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .headers(headers -> headers.setBearerAuth(properties.token()))
                .body(new ChatCompletionRequest(
                        properties.model(),
                        List.of(new Message("user", PROMPT + text)),
                        properties.maxTokens(),
                        properties.temperature()))
                .retrieve()
                .body(ChatCompletionResponse.class);
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("Hugging Face returned an empty summarization response");
        }
        String summary = response.choices().getFirst().message().content();
        if (summary == null || summary.isBlank()) {
            throw new IllegalStateException("Hugging Face returned a blank summary");
        }
        return summary.strip();
    }

    private record ChatCompletionRequest(String model, List<Message> messages, int max_tokens, double temperature) {}

    private record Message(String role, String content) {}

    private record ChatCompletionResponse(List<Choice> choices) {}

    private record Choice(Message message) {}
}
