package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.configuration.properties.KafkaProperties;
import backend.academy.linktracker.scrapper.configuration.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.configuration.properties.ScrapperProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({ScrapperProperties.class, SchedulerProperties.class, KafkaProperties.class})
public class RestClientConfig {
    @Bean
    public RestClient botRestClient(ScrapperProperties properties) {
        return RestClient.builder().baseUrl(properties.botBaseUrl()).build();
    }

    @Bean
    public RestClient githubRestClient(ScrapperProperties properties) {
        return RestClient.builder().baseUrl(properties.githubBaseUrl()).build();
    }

    @Bean
    public RestClient stackoverflowRestClient(ScrapperProperties properties) {
        return RestClient.builder().baseUrl(properties.stackoverflowBaseUrl()).build();
    }
}
