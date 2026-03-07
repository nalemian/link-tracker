package backend.academy.linktracker.scrapper.client.github;

import backend.academy.linktracker.scrapper.client.LinkParser;
import backend.academy.linktracker.scrapper.client.UpdateClient;
import java.net.URI;
import java.time.OffsetDateTime;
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
    public OffsetDateTime getLastUpdate(URI uri) {
        String[] repo = parser.parseGithub(uri);
        return gitHubClient.getLastUpdate(repo[0], repo[1]);
    }
}
