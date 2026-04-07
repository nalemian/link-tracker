package backend.academy.linktracker.scrapper.client.stackoverflow;

import backend.academy.linktracker.scrapper.client.LinkParser;
import backend.academy.linktracker.scrapper.client.UpdateClient;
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
    public OffsetDateTime getLastUpdate(URI uri) {
        long id = parser.parseStackOverflowId(uri);
        return stackOverflowClient.getLastUpdate(id);
    }
}
