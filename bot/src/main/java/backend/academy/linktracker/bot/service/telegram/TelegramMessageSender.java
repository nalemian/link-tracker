package backend.academy.linktracker.bot.service.telegram;

import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.commons.configuration.ReliableHttpExecutor;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Реализация MessageSender, использующая Telegram Bot API.
 * Отвечает за отправку сообщений в Telegram и инкапсулирует работу с TelegramBot.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TelegramMessageSender implements MessageSender {
    private static final String NAME = "telegram";

    private final TelegramBot bot;
    private final ReliableHttpExecutor httpExecutor;

    @Override
    public void send(Long chatId, String text) {
        if (chatId == null) {
            log.atWarn().addKeyValue("reason", "chat_id_null").log("Cannot send message");
            return;
        }
        if (text == null || text.isBlank()) {
            log.atWarn()
                    .addKeyValue("chat_id", chatId)
                    .addKeyValue("reason", "empty_text")
                    .log("Cannot send empty message");
            return;
        }

        try {
            httpExecutor.execute(NAME, () -> bot.execute(new SendMessage(chatId.toString(), text)));
        } catch (Exception e) {
            log.atError()
                    .addKeyValue("chat_id", chatId)
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .addKeyValue("message", e.getMessage())
                    .log("Failed to send Telegram message");
        }
    }
}
