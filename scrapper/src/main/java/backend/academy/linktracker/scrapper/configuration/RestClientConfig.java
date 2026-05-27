package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import backend.academy.linktracker.scrapper.configuration.properties.KafkaProperties;
import backend.academy.linktracker.scrapper.configuration.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.configuration.properties.ScrapperProperties;
import java.net.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({
    ScrapperProperties.class,
    SchedulerProperties.class,
    KafkaProperties.class,
    ReliabilityProperties.class
})
public class RestClientConfig {
    @Bean
    public RestClient botRestClient(ScrapperProperties properties, ReliabilityProperties reliabilityProperties) {
        return restClientBuilder(properties.botBaseUrl(), reliabilityProperties).build();
    }

    @Bean
    public RestClient githubRestClient(ScrapperProperties properties, ReliabilityProperties reliabilityProperties) {
        return restClientBuilder(properties.githubBaseUrl(), reliabilityProperties)
                .build();
    }

    @Bean
    public RestClient stackoverflowRestClient(
            ScrapperProperties properties, ReliabilityProperties reliabilityProperties) {
        return restClientBuilder(properties.stackoverflowBaseUrl(), reliabilityProperties)
                .build();
    }

    private RestClient.Builder restClientBuilder(String baseUrl, ReliabilityProperties properties) {
        var timeout = properties.http().timeout();
        var httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory);
    }
}
