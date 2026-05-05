package backend.academy.linktracker.scrapper.client.stackoverflow;

import backend.academy.linktracker.scrapper.client.LinkParser;
import backend.academy.linktracker.scrapper.client.UpdateClient;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import java.net.URI;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StackOverflowUpdateClient implements UpdateClient {

    private final StackOverflowClient stackOverflowClient;
    private final LinkParser parser;

    @Override
    public boolean supports(URI uri) {
        return parser.isStackOverflow(uri);
    }

    @Override
    public UpdateInfo getLastUpdate(URI uri) {
        long id = parser.parseStackOverflowId(uri);
        var answer = stackOverflowClient.findLatestAnswer(id);
        var comment = stackOverflowClient.findLatestComment(id);
        var latestUpdate = answer.orElse(null);
        if (comment.isPresent()) {
            var latestComment = comment.orElseThrow();
            if (latestUpdate == null || updatedAt(latestComment).isAfter(updatedAt(latestUpdate))) {
                latestUpdate = latestComment;
            }
        }
        if (latestUpdate == null) {
            throw new RuntimeException("No StackOverflow updates found");
        }
        return new UpdateInfo(
                updatedAt(latestUpdate),
                "StackOverflow question " + id,
                latestUpdate.owner().displayName(),
                latestUpdate.creationDate(),
                latestUpdate.body(),
                UpdateInfo.SourceType.STACKOVERFLOW);
    }

    private OffsetDateTime updatedAt(StackOverflowResponse.Item item) {
        return item.lastActivityDate() == null ? item.creationDate() : item.lastActivityDate();
    }
}
