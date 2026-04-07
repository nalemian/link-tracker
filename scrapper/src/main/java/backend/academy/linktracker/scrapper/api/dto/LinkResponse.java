package backend.academy.linktracker.scrapper.api.dto;

import java.net.URI;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO для возврата ответа о ссылке.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LinkResponse {
    private Long id;
    private URI url;
    private List<String> tags;
    private List<String> filters;
}
