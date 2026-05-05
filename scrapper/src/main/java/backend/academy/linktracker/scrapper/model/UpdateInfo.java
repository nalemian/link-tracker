package backend.academy.linktracker.scrapper.model;

import java.time.OffsetDateTime;

public record UpdateInfo(
        OffsetDateTime updatedAt,
        String title,
        String username,
        OffsetDateTime createdAt,
        String content,
        SourceType source) {
    public enum SourceType {
        GITHUB,
        STACKOVERFLOW
    }
}
