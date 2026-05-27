package backend.academy.linktracker.ai.configuration;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class AiRestClientConfig {

    @Bean
    @ConditionalOnProperty(name = "ai-agent.summarization.mode", havingValue = "huggingface")
    public RestClient huggingFaceRestClient(AiAgentProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.summarization().huggingFace().baseUrl())
                .build();
    }
}
