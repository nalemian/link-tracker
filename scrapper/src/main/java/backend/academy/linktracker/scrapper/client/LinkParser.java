package backend.academy.linktracker.scrapper.client;

import java.net.URI;
import org.springframework.stereotype.Component;

/**
 * Компонент для определения типа ссылки
 * и извлечения параметров для API.
 */
@Component
public class LinkParser {

    public boolean isGithub(URI url) {
        return url.getHost() != null && url.getHost().contains("github.com");
    }

    public boolean isStackOverflow(URI url) {
        return url.getHost() != null && url.getHost().contains("stackoverflow.com");
    }

    public String[] parseGithub(URI url) {
        String[] parts = url.getPath().split("/");
        if (parts.length < 3 || parts[1].isBlank() || parts[2].isBlank()) {
            throw new IllegalArgumentException("Invalid GitHub URL: " + url);
        }
        return new String[] {parts[1], parts[2]};
    }

    public long parseStackOverflowId(URI url) {
        String[] parts = url.getPath().split("/");
        if (parts.length < 3) {
            throw new IllegalArgumentException("Invalid StackOverflow URL: " + url);
        }
        try {
            return Long.parseLong(parts[2]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid StackOverflow question id: " + url);
        }
    }
}
