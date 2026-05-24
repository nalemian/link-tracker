package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.dto.ProcessedLinkUpdate;

public interface ProcessedUpdatePublisher {
    void publish(ProcessedLinkUpdate update, byte[] eventIdHeader);
}
