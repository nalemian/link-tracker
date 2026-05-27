package backend.academy.linktracker.scrapper.api.dto;

import java.net.URI;
import java.util.List;

public record LinkUpdate(Long id, URI url, String description, List<Long> tgChatIds, String author) {
    public LinkUpdate(Long id, URI url, String description, List<Long> tgChatIds) {
        this(id, url, description, tgChatIds, null);
    }
}
