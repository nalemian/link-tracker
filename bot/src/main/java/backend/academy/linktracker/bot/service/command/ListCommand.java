package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.client.dto.LinkResponse;
import backend.academy.linktracker.bot.client.exception.ChatNotFoundException;
import backend.academy.linktracker.bot.client.exception.ScrapperClientException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.service.MessageSender;
import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ListCommand implements Command {

    private final ScrapperClient scrapperClient;
    private final MessageSender sender;

    @Override
    public String name() {
        return "/list";
    }

    @Override
    public String description() {
        return "показать список отслеживаемых ссылок (можно фильтровать по тегу: /list <tag>)";
    }

    @Override
    public void handle(Long id, String[] args) {
        try {
            List<LinkResponse> links = scrapperClient.getLinks(id);
            if (links.isEmpty()) {
                sender.send(id, "Нет отслеживаемых ссылок.");
                return;
            }
            if (args.length > 0) {
                String tag = args[0];
                links = links.stream()
                    .filter(link -> link.tags() != null && link.tags().contains(tag))
                    .toList();
                if (links.isEmpty()) {
                    sender.send(id, "Нет ссылок с тегом " + tag);
                    return;
                }
            }
            String message = links.stream()
                .map(link -> link.url().toString())
                .collect(Collectors.joining("\n"));
            sender.send(id, message);
        } catch (ChatNotFoundException e) {
            sender.send(id, "Вы не зарегистрированы. Используйте /start.");
        } catch (ScrapperClientException e) {
            sender.send(id, "Произошла ошибка при получении списка ссылок.");
        }
    }
}
