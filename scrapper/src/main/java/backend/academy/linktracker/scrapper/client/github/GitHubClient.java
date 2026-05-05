package backend.academy.linktracker.scrapper.client.github;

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

    public GitHubResponse getLatestIssue(String owner, String repo) {
        try {
            var response = restClient
                    .get()
                    .uri("/repos/{owner}/{repo}/issues?state=all&sort=updated&direction=desc", owner, repo)
                    .retrieve()
                    .body(GitHubResponse[].class);

            if (response == null || response.length == 0) {
                throw new RuntimeException("No updates found");
            }
            return response[0];
        } catch (RestClientException e) {
            log.atError()
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Failed to get GitHub issues");

            throw new RuntimeException("Failed to get GitHub issues", e);
        }
    }
}
