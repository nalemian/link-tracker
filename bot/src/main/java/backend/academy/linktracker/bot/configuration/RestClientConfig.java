package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.configuration.properties.ScrapperClientProperties;
import backend.academy.linktracker.commons.configuration.properties.ReliabilityProperties;
import java.net.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({ScrapperClientProperties.class, ReliabilityProperties.class})
public class RestClientConfig {
    @Bean
    public RestClient restClient(ScrapperClientProperties properties, ReliabilityProperties reliabilityProperties) {
        var timeout = reliabilityProperties.http().timeout();
        var httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader("User-Agent", "LinkTracker")
                .requestFactory(requestFactory)
                .build();
    }
}
