package backend.academy.linktracker.bot.api;

import backend.academy.linktracker.bot.api.dto.ApiErrorResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Обработчик исключений REST API.
 */
@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {

    /**
     * Обрабатывает исключения, связанные с некорректным запросом клиента (Bad Request).
     * Возвращает HTTP 400 в формате ApiErrorResponse.
     * @param exception исключение валидации или парсинга входных данных
     * @return ResponseEntity с кодом 400
     */
    @ExceptionHandler({
        ConstraintViolationException.class,
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception exception) {
        String exceptionName = exception.getClass().getSimpleName();
        String exceptionMessage = exception.getMessage();

        log.atWarn()
                .addKeyValue("exception", exceptionName)
                .addKeyValue("message", exceptionMessage)
                .log("Received bad request");

        ApiErrorResponse response = ApiErrorResponse.builder()
                .description("Некорректные параметры запроса")
                .code("400")
                .exceptionName(exceptionName)
                .exceptionMessage(exceptionMessage)
                .stacktrace(List.of())
                .build();

        return ResponseEntity.badRequest().body(response);
    }
}
