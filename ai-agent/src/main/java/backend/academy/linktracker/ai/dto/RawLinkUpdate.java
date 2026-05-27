package backend.academy.linktracker.ai.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RawLinkUpdate {
    private Long id;
    private String description;
    private String author;
    private List<Long> tgChatIds;
}
