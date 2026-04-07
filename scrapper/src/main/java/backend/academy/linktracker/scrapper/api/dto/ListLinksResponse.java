package backend.academy.linktracker.scrapper.api.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO для возврата списка ссылок.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ListLinksResponse {
    private List<LinkResponse> links;
    private Integer size;
}
