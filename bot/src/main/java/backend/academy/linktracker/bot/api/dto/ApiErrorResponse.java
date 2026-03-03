package backend.academy.linktracker.bot.api.dto;

import java.util.List;
import lombok.*;

/**
 * DTO для возврата ответа об ошибке.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiErrorResponse {
    private String description;
    private String code;
    private String exceptionName;
    private String exceptionMessage;
    private List<String> stacktrace;
}
