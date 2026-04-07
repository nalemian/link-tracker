package backend.academy.linktracker.scrapper.api;

import backend.academy.linktracker.scrapper.api.dto.ApiErrorResponse;
import backend.academy.linktracker.scrapper.service.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.service.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.service.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.service.exception.LinkNotFoundException;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 *  Обработчик исключений REST API сервиса Scrapper.
 *  Перехватывает исключения и преобразует их в ответы
 *  в формате ApiErrorResponse.
 */
@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {

    /**
     * Обрабатывает исключения, вызванные отсутствием ресурса.
     */
    @ExceptionHandler({
        ChatNotFoundException.class,
        LinkNotFoundException.class,
    })
    public ResponseEntity<ApiErrorResponse> handleNotFound(RuntimeException exception) {
        return makeResponse(exception, 404);
    }

    /**
     * Обрабатывает исключения, вызванные конфликтами.
     */
    @ExceptionHandler({ChatAlreadyExistsException.class, LinkAlreadyTrackedException.class})
    public ResponseEntity<ApiErrorResponse> handleConflict(RuntimeException exception) {
        return makeResponse(exception, 409);
    }

    /**
     * Обрабатывает ошибки валидации и некорректного запроса (Bad Request).
     */
    @ExceptionHandler({
        ConstraintViolationException.class,
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception exception) {
        return makeResponse(exception, 400);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleInternal(Exception exception) {
        return makeResponse(exception, 500);
    }

    private ResponseEntity<ApiErrorResponse> makeResponse(Exception exception, int status) {
        log.atWarn()
                .addKeyValue("exception", exception.getClass().getSimpleName())
                .addKeyValue("message", exception.getMessage())
                .addKeyValue("status", status)
                .log("Handling an exception");

        ApiErrorResponse response = ApiErrorResponse.builder()
                .description(exception.getMessage())
                .code(String.valueOf(status))
                .exceptionName(exception.getClass().getSimpleName())
                .exceptionMessage(exception.getMessage())
                .stacktrace(List.of())
                .build();

        return ResponseEntity.status(status).body(response);
    }
}
