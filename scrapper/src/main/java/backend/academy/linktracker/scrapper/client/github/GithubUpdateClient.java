package backend.academy.linktracker.scrapper.client.github;

import backend.academy.linktracker.scrapper.client.LinkParser;
import backend.academy.linktracker.scrapper.client.UpdateClient;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GithubUpdateClient implements UpdateClient {

    private final GitHubClient gitHubClient;
    private final LinkParser parser;

    @Override
    public boolean supports(URI uri) {
        return parser.isGithub(uri);
    }

    @Override
    public UpdateInfo getLastUpdate(URI uri) {
        String[] repo = parser.parseGithub(uri);
        var issue = gitHubClient.getLatestIssue(repo[0], repo[1]);
        return new UpdateInfo(
                issue.updatedAt() == null ? issue.createdAt() : issue.updatedAt(),
                issue.title(),
                issue.user().login(),
                issue.createdAt(),
                issue.body(),
                UpdateInfo.SourceType.GITHUB);
    }
}
