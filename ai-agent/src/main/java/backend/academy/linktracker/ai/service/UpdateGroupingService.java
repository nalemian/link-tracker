package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import backend.academy.linktracker.ai.dto.Priority;
import backend.academy.linktracker.ai.dto.ProcessedLinkUpdate;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

@Service
public class UpdateGroupingService {
    private final long windowMs;
    private final TaskScheduler taskScheduler;
    private final ProcessedUpdatePublisher publisher;
    private final Map<Long, List<Update>> updatesByChatId = new HashMap<>();

    public UpdateGroupingService(
            AiAgentProperties properties, TaskScheduler taskScheduler, ProcessedUpdatePublisher publisher) {
        this.windowMs = properties.grouping().windowMs();
        this.taskScheduler = taskScheduler;
        this.publisher = publisher;
    }

    public void submit(ProcessedLinkUpdate update, byte[] eventIdHeader) {
        if (update.tgChatIds() == null || update.tgChatIds().isEmpty()) {
            return;
        }
        for (Long chatId : update.tgChatIds()) {
            if (chatId != null) {
                submitForChat(update, chatId, eventIdHeader);
            }
        }
    }

    private synchronized void submitForChat(ProcessedLinkUpdate update, Long chatId, byte[] eventIdHeader) {
        boolean firstUpdate = !updatesByChatId.containsKey(chatId);
        updatesByChatId.computeIfAbsent(chatId, ignored -> new ArrayList<>()).add(new Update(update, eventIdHeader));
        if (firstUpdate) {
            taskScheduler.schedule(() -> publishUpdates(chatId), Instant.now().plus(Duration.ofMillis(windowMs)));
        }
    }

    synchronized void publishUpdates(Long chatId) {
        List<Update> updates = updatesByChatId.remove(chatId);
        if (updates == null || updates.isEmpty()) {
            return;
        }
        publisher.publish(toUpdate(chatId, updates), updates.getFirst().eventIdHeader());
    }

    private ProcessedLinkUpdate toUpdate(Long chatId, List<Update> updates) {
        if (updates.size() == 1) {
            ProcessedLinkUpdate update = updates.getFirst().update();
            return new ProcessedLinkUpdate(update.id(), update.description(), List.of(chatId), update.priority());
        }
        ProcessedLinkUpdate firstUpdate = updates.getFirst().update();
        Priority priority = updates.stream()
                .map(update -> update.update().priority())
                .max(Comparator.comparingInt(Priority::ordinal))
                .orElse(Priority.MEDIUM);
        return new ProcessedLinkUpdate(firstUpdate.id(), numberedDescription(updates), List.of(chatId), priority);
    }

    private String numberedDescription(List<Update> updates) {
        List<String> lines = new ArrayList<>();
        for (int index = 0; index < updates.size(); index++) {
            lines.add((index + 1) + ". " + updates.get(index).update().description());
        }
        return String.join("\n", lines);
    }

    private record Update(ProcessedLinkUpdate update, byte[] eventIdHeader) {}
}
