package backend.academy.linktracker.scrapper.client.github;

import java.time.OffsetDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class GitHubClient {

    private final RestClient restClient;

    public GitHubClient(@Qualifier("githubRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public OffsetDateTime getLastUpdate(String owner, String repo) {
        try {
            var response = restClient
                    .get()
                    .uri("/repos/{owner}/{repo}", owner, repo)
                    .retrieve()
                    .body(GitHubResponse.class);

            if (response == null || response.updatedAt() == null) {
                throw new RuntimeException("Invalid GitHub response");
            }
            return response.updatedAt();
        } catch (RestClientException e) {
            log.atError()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Failed to use GitHub API");

            throw new RuntimeException("Failed to use GitHub API", e);
        }
    }
}
