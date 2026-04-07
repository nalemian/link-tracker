package backend.academy.linktracker.scrapper.repository.orm.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;

@Getter
@Entity
@Table(name = "link_tag")
@IdClass(LinkTagId.class)
public class JpaLinkTagEntity {
    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_id", nullable = false)
    private JpaChatEntity chat;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "link_id", nullable = false)
    private JpaLinkEntity link;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tag_id", nullable = false)
    private JpaTagEntity tag;

    public JpaLinkTagEntity() {}

    public JpaLinkTagEntity(JpaChatEntity chat, JpaLinkEntity link, JpaTagEntity tag) {
        this.chat = chat;
        this.link = link;
        this.tag = tag;
    }
}
