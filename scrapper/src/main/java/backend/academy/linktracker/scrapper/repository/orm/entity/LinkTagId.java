package backend.academy.linktracker.scrapper.repository.orm.entity;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class LinkTagId implements Serializable {
    private Long chat;
    private Long link;
    private Long tag;
}
