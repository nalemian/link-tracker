package backend.academy.linktracker.bot.service.command;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.client.exception.ChatNotFoundException;
import backend.academy.linktracker.bot.client.exception.LinkNotFoundException;
import backend.academy.linktracker.bot.client.exception.ScrapperClientException;
import backend.academy.linktracker.bot.service.MessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.net.URI;

@Component
@RequiredArgsConstructor
public class UntrackCommand implements Command {

    private final MessageSender sender;
    private final ScrapperClient scrapperClient;

    @Override
    public String name() {
        return "/untrack";
    }

    @Override
    public String description() {
        return "убрать отслеживание ссылки (/untrack <url>)";
    }

    @Override
    public void handle(Long id, String[] args) {
        if (args.length == 0) {
            sender.send(id, "Укажите ссылку: /untrack <url>");
            return;
        }
        try {
            URI uri = URI.create(args[0]);
            scrapperClient.removeLink(id, uri);
            sender.send(id, "Ссылка удалена из отслеживания.");
        } catch (ChatNotFoundException e) {
            sender.send(id, "Вы не зарегистрированы. Используйте /start.");
        } catch (LinkNotFoundException e) {
            sender.send(id, "Ссылка не найдена.");
        } catch (ScrapperClientException e) {
            sender.send(id, "Произошла ошибка при удалении ссылки.");
        }
    }
}
