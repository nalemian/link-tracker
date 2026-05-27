package backend.academy.linktracker.bot.api.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO для входящего уведомления от Scrapper.
 */
@Getter
@Setter
@NoArgsConstructor
public class LinkUpdate {
    private Long id;
    private String url;
    private String description;

    @NotEmpty
    private List<Long> tgChatIds;

    private String priority;

    public LinkUpdate(Long id, String url, String description, List<Long> tgChatIds) {
        this(id, url, description, tgChatIds, null);
    }

    public LinkUpdate(Long id, String url, String description, List<Long> tgChatIds, String priority) {
        this.id = id;
        this.url = url;
        this.description = description;
        this.tgChatIds = tgChatIds;
        this.priority = priority;
    }
}
