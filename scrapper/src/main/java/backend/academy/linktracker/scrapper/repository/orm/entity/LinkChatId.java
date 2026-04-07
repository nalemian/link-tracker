package backend.academy.linktracker.scrapper.repository.orm.entity;

import java.io.Serializable;
import java.util.Objects;

public class LinkChatId implements Serializable {
    private Long chat;
    private Long link;

    public LinkChatId() {}

    public LinkChatId(Long chat, Long link) {
        this.chat = chat;
        this.link = link;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LinkChatId linkChatId)) return false;
        return Objects.equals(chat, linkChatId.chat) && Objects.equals(link, linkChatId.link);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chat, link);
    }
}
