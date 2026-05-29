package backend.academy.linktracker.bot.api;

import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import backend.academy.linktracker.bot.metrics.BotMetrics;
import backend.academy.linktracker.bot.service.MessageSender;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST-контроллер для получения уведомлений от Scrapper.
 */
@RestController
@RequestMapping
@Slf4j
@RequiredArgsConstructor
public class UpdatesController {

    private final MessageSender messageSender;
    private final BotMetrics metrics;

    /**
     * Обрабатывает уведомление об обновлении ссылки.
     * @param update данные обновления
     * @return 200 OK при успешной обработке
     */
    @PostMapping("/updates")
    public ResponseEntity<Void> handleUpdate(@Valid @RequestBody LinkUpdate update) {
        log.atInfo()
                .addKeyValue("link_id", update.getId())
                .addKeyValue("uri", update.getUrl())
                .addKeyValue("chat_ids_count", update.getTgChatIds().size())
                .log("Received link update");

        for (Long chatId : update.getTgChatIds()) {
            String text = update.getDescription();
            if (update.getUrl() != null) {
                text += "\n" + update.getUrl();
            }
            messageSender.send(chatId, text);
            metrics.incrementSentNotification();
        }
        return ResponseEntity.ok().build();
    }
}
