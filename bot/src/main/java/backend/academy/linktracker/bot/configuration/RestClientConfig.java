package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.configuration.properties.ScrapperClientProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(ScrapperClientProperties.class)
public class RestClientConfig {
    @Bean
    public RestClient restClient(ScrapperClientProperties properties) {
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader("User-Agent", "LinkTracker")
                .build();
    }
}
