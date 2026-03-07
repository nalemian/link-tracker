package backend.academy.linktracker.scrapper.client.github;

import java.time.OffsetDateTime;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GitHubClient {

    private final RestClient restClient;

    public GitHubClient(@Qualifier("githubRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public OffsetDateTime getLastUpdate(String owner, String repo) {
        var response = restClient
                .get()
                .uri("/repos/{owner}/{repo}", owner, repo)
                .retrieve()
                .body(GitHubResponse.class);

        if (response == null || response.updatedAt() == null) {
            throw new RuntimeException("Invalid GitHub response");
        }
        return response.updatedAt();
    }
}
