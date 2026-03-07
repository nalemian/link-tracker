package backend.academy.linktracker.scrapper.client;

import java.net.URI;
import org.springframework.stereotype.Component;

/**
 * Компонент для определения типа ссылки
 * и извлечения параметров для API.
 */
@Component
public class LinkParser {

    public boolean isGithub(URI uri) {
        return uri.getHost().contains("github.com");
    }

    public boolean isStackOverflow(URI uri) {
        return uri.getHost().contains("stackoverflow.com");
    }

    public String[] parseGithub(URI uri) {
        String[] parts = uri.getPath().split("/");
        return new String[] {parts[1], parts[2]};
    }

    public long parseStackOverflowId(URI uri) {
        String[] parts = uri.getPath().split("/");
        return Long.parseLong(parts[2]);
    }
}
