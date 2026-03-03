package backend.academy.linktracker.scrapper.api;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.service.LinkService;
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
@RequestMapping("/links")
@Slf4j
@RequiredArgsConstructor
public class LinkController {

    private final LinkService linkService;

    @GetMapping
    public ResponseEntity<ListLinksResponse> getLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        log.atInfo().addKeyValue("chat_id", chatId).log("Received get links request");
        var linkEntities = linkService.showLinks(chatId);
        var responseLinks = linkEntities.stream()
                .map(entity -> LinkResponse.builder()
                        .id(entity.id())
                        .url(entity.link())
                        .tags(entity.tags())
                        .filters(entity.filters())
                        .build())
                .toList();
        return ResponseEntity.ok(ListLinksResponse.builder()
                .links(responseLinks)
                .size(responseLinks.size())
                .build());
    }

    @PostMapping
    public ResponseEntity<LinkResponse> addLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody AddLinkRequest request) {
        log.atInfo()
                .addKeyValue("chat_id", chatId)
                .addKeyValue("link", request.getLink())
                .log("Received add link request");

        var linkEntity = linkService.addLink(chatId, request.getLink(), request.getTags(), request.getFilters());

        return ResponseEntity.ok(LinkResponse.builder()
                .id(linkEntity.id())
                .url(linkEntity.link())
                .tags(linkEntity.tags())
                .filters(linkEntity.filters())
                .build());
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> removeLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @Valid @RequestBody RemoveLinkRequest request) {
        log.atInfo()
                .addKeyValue("chat_id", chatId)
                .addKeyValue("link", request.getLink())
                .log("Received remove link request");

        var linkEntity = linkService.removeLink(chatId, request.getLink());

        return ResponseEntity.ok(LinkResponse.builder()
                .id(linkEntity.id())
                .url(linkEntity.link())
                .tags(linkEntity.tags())
                .filters(linkEntity.filters())
                .build());
    }
}
