package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.service.cache.LinkListCache;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LinkResponseService {

    private final LinkService linkService;
    private final LinkListCache linkListCache;

    public ListLinksResponse getLinks(Long chatId) {
        return linkListCache.get(chatId).orElseGet(() -> {
            var responseLinks = linkService.showLinks(chatId).stream()
                    .map(entity -> LinkResponse.builder()
                            .id(entity.id())
                            .url(entity.link())
                            .tags(entity.tags())
                            .build())
                    .toList();
            var response = ListLinksResponse.builder()
                    .links(responseLinks)
                    .size(responseLinks.size())
                    .build();
            linkListCache.put(chatId, response);
            return response;
        });
    }

    public LinkResponse addLink(Long chatId, URI link, List<String> tags) {
        var linkEntity = linkService.addLink(chatId, link, tags);
        linkListCache.invalidate(chatId);
        return LinkResponse.builder()
                .id(linkEntity.id())
                .url(linkEntity.link())
                .tags(linkEntity.tags())
                .build();
    }

    public LinkResponse removeLink(Long chatId, URI link) {
        var linkEntity = linkService.removeLink(chatId, link);
        linkListCache.invalidate(chatId);
        return LinkResponse.builder()
                .id(linkEntity.id())
                .url(linkEntity.link())
                .tags(linkEntity.tags())
                .build();
    }
}
