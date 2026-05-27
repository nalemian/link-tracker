package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.dto.Priority;
import backend.academy.linktracker.ai.dto.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.dto.RawLinkUpdate;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class UpdateProcessingService {
    private final UpdateFilter updateFilter;
    private final Summarizer summarizer;

    public UpdateProcessingService(UpdateFilter updateFilter, Summarizer summarizer) {
        this.updateFilter = updateFilter;
        this.summarizer = summarizer;
    }

    public Optional<ProcessedLinkUpdate> process(RawLinkUpdate update) {
        if (!updateFilter.shouldProcess(update)) {
            return Optional.empty();
        }
        String description = summarizer.summarize(update.getDescription());
        return Optional.of(new ProcessedLinkUpdate(update.getId(), description, update.getTgChatIds(), Priority.HIGH));
    }
}
