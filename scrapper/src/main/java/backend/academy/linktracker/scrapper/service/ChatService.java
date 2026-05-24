package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.cache.LinkListCache;
import backend.academy.linktracker.scrapper.service.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.service.exception.ChatNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Сервис управления Telegram-чатами.
 * Отвечает за регистрацию и удаление чатов.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatRepository chatRepository;
    private final LinkRepository linkRepository;
    private final LinkListCache linkListCache;

    public void registerChat(Long chatId) {
        if (chatRepository.exists(chatId)) {
            throw new ChatAlreadyExistsException(chatId);
        }
        chatRepository.add(chatId);
        log.atInfo().addKeyValue("chat_id", chatId).log("Chat registered");
    }

    public void deleteChat(Long chatId) {
        if (!chatRepository.exists(chatId)) {
            throw new ChatNotFoundException(chatId);
        }
        chatRepository.remove(chatId);
        linkRepository.removeAll(chatId);
        linkListCache.invalidate(chatId);
        log.atInfo().addKeyValue("chat_id", chatId).log("Chat deleted");
    }
}
