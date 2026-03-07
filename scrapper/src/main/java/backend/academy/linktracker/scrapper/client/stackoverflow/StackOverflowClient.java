package backend.academy.linktracker.scrapper.client.stackoverflow;

import java.time.OffsetDateTime;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class StackOverflowClient {

    private final RestClient restClient;

    public StackOverflowClient(@Qualifier("stackoverflowRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public OffsetDateTime getLastUpdate(long questionId) {
        var response = restClient
                .get()
                .uri("/questions/{id}?site=stackoverflow", questionId)
                .retrieve()
                .body(StackOverflowResponse.class);

        if (response == null || response.items() == null || response.items().isEmpty()) {
            throw new RuntimeException("Invalid StackOverflow response");
        }
        return response.items().getFirst().lastActivityDate();
    }
}
