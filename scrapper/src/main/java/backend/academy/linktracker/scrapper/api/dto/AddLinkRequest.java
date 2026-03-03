package backend.academy.linktracker.scrapper.api.dto;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO для добавления отслеживания ссылки.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AddLinkRequest {

    @NotNull
    private URI link;

    private List<String> tags;

    private List<String> filters;
}
