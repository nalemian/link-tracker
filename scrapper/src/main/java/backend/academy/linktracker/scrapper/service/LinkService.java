package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.service.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.service.exception.LinkNotFoundException;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Сервис управления отслеживаемыми ссылками.
 * Отвечает за добавление, удаление и получение ссылок.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LinkService {

    private final LinkRepository linkRepository;
    private final ChatRepository chatRepository;

    @Transactional(readOnly = true)
    public List<LinkEntity> showLinks(Long chatId) {
        checkChatExistence(chatId);
        return linkRepository.findUserLinks(chatId);
    }

    @Transactional
    public LinkEntity addLink(Long chatId, URI link, List<String> tags) {
        checkChatExistence(chatId);
        if (linkRepository.isTracked(chatId, link)) {
            throw new LinkAlreadyTrackedException(link);
        }
        LinkEntity linkEntity = linkRepository.save(chatId, link, tags);
        log.atInfo().addKeyValue("chat_id", chatId).addKeyValue("link", link).log("Link added");

        return linkEntity;
    }

    @Transactional
    public LinkEntity removeLink(Long chatId, URI link) {
        checkChatExistence(chatId);
        if (!linkRepository.isTracked(chatId, link)) {
            throw new LinkNotFoundException(link);
        }
        LinkEntity linkEntity = linkRepository.remove(chatId, link);
        log.atInfo().addKeyValue("chat_id", chatId).addKeyValue("link", link).log("Link removed");

        return linkEntity;
    }

    private void checkChatExistence(Long chatId) {
        if (!chatRepository.exists(chatId)) {
            throw new ChatNotFoundException(chatId);
        }
    }
}
