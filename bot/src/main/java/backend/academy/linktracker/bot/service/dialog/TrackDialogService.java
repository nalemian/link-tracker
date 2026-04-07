package backend.academy.linktracker.bot.service.dialog;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.client.exception.ChatNotFoundException;
import backend.academy.linktracker.bot.client.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.bot.client.exception.LinkNotFoundException;
import backend.academy.linktracker.bot.client.exception.ScrapperClientException;
import backend.academy.linktracker.bot.service.MessageSender;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Сервис управления диалогом команды /track.
 * Отвечает за пошаговую обработку ввода пользователя.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TrackDialogService {
    private final TrackDialogRepository repository;
    private final MessageSender sender;
    private final ScrapperClient scrapperClient;

    public void start(Long chatId) {
        repository.save(new TrackDialogState(chatId, TrackStep.WAITING_FOR_LINK, null, null));
        sender.send(chatId, "Отправьте ссылку для отслеживания или /cancel для отмены.");
    }

    public void cancel(Long chatId) {
        repository.remove(chatId);
    }

    public boolean isActive(Long chatId) {
        return repository.exists(chatId);
    }

    public void handleMessage(Long chatId, String message) {
        TrackDialogState session = repository.find(chatId);
        if (session == null) return;
        switch (session.step()) {
            case WAITING_FOR_LINK -> handleLink(chatId, message);
            case WAITING_FOR_TAGS -> handleTags(chatId, message);
        }
    }

    public void handleLink(Long chatId, String message) {
        try {
            URI url = URI.create(message.trim());
            if (url.getScheme() == null
                    || url.getHost() == null
                    || (!"http".equalsIgnoreCase(url.getScheme()) && !"https".equalsIgnoreCase(url.getScheme()))) {
                sender.send(chatId, "Некорректная ссылка, отправьте ссылку в формате http:// или https://");
                return;
            }
            repository.save(new TrackDialogState(chatId, TrackStep.WAITING_FOR_TAGS, url, null));
            sender.send(chatId, "Введите теги через запятую c пробелом или отправьте '-', чтобы пропустить.");
        } catch (Exception e) {
            log.atWarn()
                    .addKeyValue("chat_id", chatId)
                    .addKeyValue("message", message)
                    .log("Invalid link format");

            sender.send(chatId, "Некорректная ссылка, попробуйте ещё раз.");
        }
    }

    public void handleTags(Long chatId, String message) {
        TrackDialogState session = repository.find(chatId);
        List<String> tags;
        if ("-".equals(message.trim())) tags = List.of();
        else {
            tags = Arrays.stream(message.split(", "))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .toList();
        }
        repository.remove(chatId);
        try {
            scrapperClient.addLink(chatId, session.link(), tags);
            sender.send(chatId, "Ссылка добавлена.");
        } catch (LinkAlreadyTrackedException e) {
            sender.send(chatId, "Эта ссылка уже отслеживается.");
        } catch (ChatNotFoundException e) {
            sender.send(chatId, "Вы не зарегистрированы. Используйте /start.");
        } catch (ScrapperClientException e) {
            log.atWarn()
                    .addKeyValue("chat_id", chatId)
                    .addKeyValue("link", session.link())
                    .log("Failed to register link");

            sender.send(chatId, "Произошла ошибка при добавлении ссылки.");
        }
    }

    public void untrack(Long chatId, String message) {
        try {
            URI uri = URI.create(message.trim());
            scrapperClient.removeLink(chatId, uri);
            sender.send(chatId, "Ссылка удалена из отслеживания.");
        } catch (ChatNotFoundException e) {
            sender.send(chatId, "Вы не зарегистрированы. Используйте /start.");
        } catch (LinkNotFoundException e) {
            sender.send(chatId, "Ссылка не найдена.");
        } catch (ScrapperClientException e) {
            log.atWarn()
                    .addKeyValue("chat_id", chatId)
                    .addKeyValue("url", message)
                    .log("Failed to untrack link");

            sender.send(chatId, "Произошла ошибка при удалении ссылки.");
        }
    }
}
