package backend.academy.linktracker.scrapper.client.stackoverflow;

import java.util.Optional;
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

    public StackOverflowResponse.Item getLatestAnswer(long questionId) {
        return findLatestAnswer(questionId).orElseThrow(() -> new RuntimeException("No answers found"));
    }

    public Optional<StackOverflowResponse.Item> findLatestAnswer(long questionId) {
        try {
            var response = restClient
                    .get()
                    .uri(
                            "/questions/{id}/answers?site=stackoverflow&filter=withbody&order=desc&sort=activity",
                            questionId)
                    .retrieve()
                    .body(StackOverflowResponse.class);

            if (response == null || response.items() == null || response.items().isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(response.items().getFirst());
        } catch (RestClientException e) {
            log.atError()
                    .addKeyValue("question_id", questionId)
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Failed to get StackOverflow answers");

            throw new RuntimeException("Failed to get StackOverflow answers", e);
        }
    }

    public Optional<StackOverflowResponse.Item> findLatestComment(long questionId) {
        try {
            var response = restClient
                    .get()
                    .uri(
                            "/questions/{id}/comments?site=stackoverflow&filter=withbody&order=desc&sort=creation",
                            questionId)
                    .retrieve()
                    .body(StackOverflowResponse.class);
            if (response == null || response.items() == null || response.items().isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(response.items().getFirst());
        } catch (RestClientException e) {
            log.atError()
                    .addKeyValue("question_id", questionId)
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Failed to get StackOverflow comments");
            throw new RuntimeException("Failed to get StackOverflow comments", e);
        }
    }
}
