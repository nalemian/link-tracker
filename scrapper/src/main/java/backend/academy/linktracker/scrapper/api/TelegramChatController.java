package backend.academy.linktracker.scrapper.api;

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
public class TelegramChatController {

    @PostMapping("/{id}")
    public ResponseEntity<Void> registerChat(@PathVariable Long id) {
        log.atInfo().addKeyValue("chat_id", id).log("Received request to register a new chat");
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChat(@PathVariable Long id) {
        log.atInfo().addKeyValue("chat_id", id).log("Received request to delete a chat");
        return ResponseEntity.ok().build();
    }
}
