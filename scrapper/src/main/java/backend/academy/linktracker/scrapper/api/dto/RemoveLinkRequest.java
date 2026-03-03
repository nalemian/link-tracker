package backend.academy.linktracker.scrapper.api.dto;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO для удаления отслеживания ссылки.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RemoveLinkRequest {
    @NotNull
    private URI link;
}
