package backend.academy.linktracker.scrapper.api;

import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST-контроллер для регистрации и удаления Telegram-чатов.
 */
@RestController
@RequestMapping("/tg-chat")
@Slf4j
@RequiredArgsConstructor
public class TelegramChatController {

    private final ChatService chatService;
    private final ScrapperMetrics metrics;

    @PostMapping("/{id}")
    public ResponseEntity<Void> registerChat(@PathVariable("id") Long id) {
        metrics.incrementApiRequest("bot");
        log.atInfo().addKeyValue("chat_id", id).log("Received request to register a new chat");
        chatService.registerChat(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChat(@PathVariable("id") Long id) {
        metrics.incrementApiRequest("bot");
        log.atInfo().addKeyValue("chat_id", id).log("Received request to delete a chat");
        chatService.deleteChat(id);
        return ResponseEntity.ok().build();
    }
}
