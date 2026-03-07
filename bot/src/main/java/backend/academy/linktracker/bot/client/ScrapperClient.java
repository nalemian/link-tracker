package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.client.dto.LinkResponse;
import java.net.URI;
import java.util.List;

public interface ScrapperClient {
    void registerChat(Long chatId);

    void deleteChat(Long chatId);

    void addLink(Long chatId, URI link, List<String> tags);

    void removeLink(Long chatId, URI link);

    List<LinkResponse> getLinks(Long chatId);
}
