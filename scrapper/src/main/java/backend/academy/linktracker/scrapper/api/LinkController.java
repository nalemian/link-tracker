package backend.academy.linktracker.scrapper.api;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.service.LinkResponseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST-контроллер для управления отслеживаемыми ссылками.
 */
@RestController
@RequestMapping("/list")
@Slf4j
@RequiredArgsConstructor
public class LinkController {

    private final LinkResponseService linkResponseService;
    private final ScrapperMetrics metrics;

    @GetMapping
    public ResponseEntity<ListLinksResponse> getLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        metrics.incrementApiRequest("bot");
        log.atInfo().addKeyValue("chat_id", chatId).log("Received get links request");
        return ResponseEntity.ok(linkResponseService.getLinks(chatId));
    }

    @PostMapping
    public ResponseEntity<LinkResponse> addLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody AddLinkRequest request) {
        metrics.incrementApiRequest("bot");
        log.atInfo()
                .addKeyValue("chat_id", chatId)
                .addKeyValue("link", request.getLink())
                .log("Received add link request");

        return ResponseEntity.ok(linkResponseService.addLink(chatId, request.getLink(), request.getTags()));
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> removeLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody RemoveLinkRequest request) {
        metrics.incrementApiRequest("bot");
        log.atInfo()
                .addKeyValue("chat_id", chatId)
                .addKeyValue("link", request.getLink())
                .log("Received remove link request");

        return ResponseEntity.ok(linkResponseService.removeLink(chatId, request.getLink()));
    }
}
