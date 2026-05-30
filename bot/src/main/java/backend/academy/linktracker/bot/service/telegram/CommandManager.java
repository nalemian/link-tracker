package backend.academy.linktracker.bot.service.telegram;

import backend.academy.linktracker.bot.metrics.BotMetrics;
import backend.academy.linktracker.bot.service.MessageSender;
import backend.academy.linktracker.bot.service.command.Command;
import backend.academy.linktracker.bot.service.command.HelpCommand;
import backend.academy.linktracker.bot.service.dialog.TrackDialogService;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SetMyCommands;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Компонент для интеграции Telegram-бота и диспетчеризации команд.
 */
@Slf4j
@Component
public class CommandManager {
    private final Map<String, Command> commands;
    private final Command unknownCommand;
    private final TrackDialogService trackDialogService;
    private final MessageSender messageSender;
    private final BotMetrics metrics;

    /**
     * Создаёт диспетчер команд, регистрирует команды в меню Telegram и запускает обработку обновлений.
     * @param commandList список всех команд
     * @param bot экземпляр Telegram-бота
     */
    public CommandManager(
            List<Command> commandList,
            TelegramBot bot,
            TrackDialogService trackDialogService,
            MessageSender messageSender,
            BotMetrics metrics) {
        this.commands = commandList.stream().collect(Collectors.toMap(Command::name, Function.identity()));
        this.trackDialogService = trackDialogService;
        this.messageSender = messageSender;
        this.metrics = metrics;
        this.unknownCommand = commands.get("unknown");

        HelpCommand helpCommand = (HelpCommand) commands.get("/help");
        helpCommand.setCommands(new ArrayList<>(commands.values()));

        BotCommand[] botCommands = this.getAllCommands().stream()
                .filter(cmd -> !cmd.name().equals("unknown"))
                .map(cmd -> new BotCommand(cmd.name(), cmd.description()))
                .toArray(BotCommand[]::new);

        try {
            bot.execute(new SetMyCommands(botCommands));
        } catch (RuntimeException e) {
            log.atWarn()
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .addKeyValue("message", e.getMessage())
                    .log("Failed to register Telegram command menu");
        }

        log.info("Initializing UpdatesListener");
        bot.setUpdatesListener(updates -> {
            log.atDebug().addKeyValue("updates_number", updates.size()).log("Received updates");
            for (var update : updates) {
                try {
                    log.atDebug().addKeyValue("update_id", update.updateId()).log("Processing update");
                    this.manage(update);
                } catch (Exception e) {
                    log.atError()
                            .addKeyValue("update_id", update.updateId())
                            .addKeyValue("exception", e.getClass().getSimpleName())
                            .addKeyValue("message", e.getMessage())
                            .log("Error processing update");
                }
            }
            return com.pengrad.telegrambot.UpdatesListener.CONFIRMED_UPDATES_ALL;
        });
    }

    /**
     * Возвращает все зарегистрированные команды.
     */
    public Collection<Command> getAllCommands() {
        return commands.values();
    }

    /**
     * Обрабатывает входящее обновление: определяет команду, обрабатывает диалог, делегирует выполнение.
     * При отсутствии подходящей команды используется UnknownCommand.
     *
     * @param update входящее обновление Telegram
     */
    public void manage(Update update) {
        if (update.message() == null || update.message().text() == null) {
            log.atInfo().addKeyValue("update_id", update.updateId()).log("Skipping update without text message");
            return;
        }
        String text = update.message().text();
        Long chatId = update.message().chat().id();
        metrics.incrementTelegramRequest();

        try {
            if (text.startsWith("/")) {
                String[] parts = text.split("\\s+");
                String commandName = parts[0];
                String[] args = Arrays.copyOfRange(parts, 1, parts.length);
                if (trackDialogService.isActive(chatId)
                        && !commandName.equals("/cancel")
                        && !commandName.equals("/track")) {
                    trackDialogService.cancel(chatId);
                    messageSender.send(chatId, "Процесс отслеживания отменён.");
                    log.atInfo()
                            .addKeyValue("chat_id", chatId)
                            .addKeyValue("reason", "interrupted by user command")
                            .log("Cancelled tracking dialog");
                }
                Command command = commands.getOrDefault(commandName, unknownCommand);
                log.atInfo()
                        .addKeyValue("text", text)
                        .addKeyValue("command_handler", command.name())
                        .addKeyValue("chat_id", chatId)
                        .log("Found command");

                metrics.incrementCommandRequest(command.name(), "command");
                metrics.recordCommandDuration("telegram_command", command.name(), () -> command.handle(chatId, args));
                return;
            }

            if (trackDialogService.isActive(chatId)) {
                log.atInfo()
                        .addKeyValue("chat_id", chatId)
                        .addKeyValue("text", text)
                        .log("Handling dialog non-command message");

                metrics.incrementCommandRequest("dialog_message", "dialog");
                trackDialogService.handleMessage(chatId, text);
                return;
            }

            metrics.incrementCommandRequest(unknownCommand.name(), "message");
            unknownCommand.handle(chatId, new String[0]);
        } catch (Exception e) {
            log.atError()
                    .addKeyValue("chat_id", chatId)
                    .addKeyValue("command", text)
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("Error handling command");
        }
    }
}
