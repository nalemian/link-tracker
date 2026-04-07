package backend.academy.linktracker.scrapper.client.stackoverflow;

import java.time.OffsetDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class StackOverflowClient {

    private final RestClient restClient;

    public StackOverflowClient(@Qualifier("stackoverflowRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public OffsetDateTime getLastUpdate(long questionId) {
        try {
            var response = restClient
                    .get()
                    .uri("/questions/{id}?site=stackoverflow", questionId)
                    .retrieve()
                    .body(StackOverflowResponse.class);

            if (response == null || response.items() == null || response.items().isEmpty()) {
                throw new RuntimeException("Invalid StackOverflow response");
            }
            return response.items().getFirst().lastActivityDate();
        } catch (RestClientException e) {
            log.atError()
                    .addKeyValue("question_id", questionId)
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Failed to use StackOverflow API");

            throw new RuntimeException("Failed to use StackOverflow API", e);
        }
    }
}
