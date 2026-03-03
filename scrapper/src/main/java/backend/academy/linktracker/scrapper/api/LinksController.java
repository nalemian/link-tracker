package backend.academy.linktracker.scrapper.api;

import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/tg-chat")
@Slf4j
public class LinksController {

    @GetMapping
    public ResponseEntity<ListLinksResponse> getLinks(@RequestHeader("Tg-Chat-Id") Long id) {
        log.atInfo().addKeyValue("chat_id", id).log("Received get links request");
        return ResponseEntity.ok(
                ListLinksResponse.builder().links(List.of()).size(0).build());
    }

    @PostMapping
    public ResponseEntity<LinkResponse> addLink(
            @RequestHeader("Tg-Chat-Id") Long id, @Valid @RequestBody AddLinkRequest request) {
        log.atInfo()
                .addKeyValue("chat_id", id)
                .addKeyValue("link", request.getLink())
                .log("Received add link request");

        return ResponseEntity.ok(LinkResponse.builder()
                .id(1L)
                .url(request.getLink())
                .tags(request.getTags())
                .filters(request.getFilters())
                .build());
    }

    @DeleteMapping
    public ResponseEntity<LinkResponse> removeLink(
            @RequestHeader("Tg-Chat-Id") Long id, @Valid @RequestBody RemoveLinkRequest request) {
        log.atInfo()
                .addKeyValue("chat_id", id)
                .addKeyValue("link", request.getLink())
                .log("Received remove link request");

        return ResponseEntity.ok(LinkResponse.builder()
                .id(1L)
                .url(request.getLink())
                .tags(List.of())
                .filters(List.of())
                .build());
    }
}
