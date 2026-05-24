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
    private final PrioritizationService prioritizationService;

    public UpdateProcessingService(
            UpdateFilter updateFilter, Summarizer summarizer, PrioritizationService prioritizationService) {
        this.updateFilter = updateFilter;
        this.summarizer = summarizer;
        this.prioritizationService = prioritizationService;
    }

    public Optional<ProcessedLinkUpdate> process(RawLinkUpdate update) {
        if (!updateFilter.shouldProcess(update)) {
            return Optional.empty();
        }
        String description = summarizer.summarize(update.getDescription());
        Priority priority = prioritizationService.prioritize(update.getDescription());
        return Optional.of(new ProcessedLinkUpdate(update.getId(), description, update.getTgChatIds(), priority));
    }
}
