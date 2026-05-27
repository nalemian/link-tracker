package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "ai-agent.summarization.mode", havingValue = "stub")
public class TruncatingSummarizer implements Summarizer {
    private final int threshold;

    public TruncatingSummarizer(AiAgentProperties properties) {
        this.threshold = properties.summarization().threshold();
    }

    @Override
    public String summarize(String text) {
        if (text == null || text.length() <= threshold) {
            return text;
        }
        return text.substring(0, threshold) + "...";
    }
}
