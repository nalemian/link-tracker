package backend.academy.linktracker.bot.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO для входящего уведомления от Scrapper.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LinkUpdate {

    @NotNull
    private Long id;

    @NotNull
    private String url;

    private String description;

    @NotEmpty
    private List<Long> tgChatIds;
}
