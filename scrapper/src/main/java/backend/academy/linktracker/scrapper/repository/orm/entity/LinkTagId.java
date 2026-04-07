package backend.academy.linktracker.scrapper.repository.orm.entity;

import java.io.Serializable;
import java.util.Objects;

public class LinkTagId implements Serializable {
    private Long chat;
    private Long link;
    private Long tag;

    public LinkTagId() {}

    public LinkTagId(Long chat, Long link, Long tag) {
        this.chat = chat;
        this.link = link;
        this.tag = tag;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LinkTagId linkTagId)) return false;
        return Objects.equals(chat, linkTagId.chat)
                && Objects.equals(link, linkTagId.link)
                && Objects.equals(tag, linkTagId.tag);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chat, link, tag);
    }
}
