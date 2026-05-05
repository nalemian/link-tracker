package backend.academy.linktracker.scrapper.client.stackoverflow;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;

public record StackOverflowResponse(List<Item> items) {
    public record Item(
            @JsonProperty("creation_date") OffsetDateTime creationDate,
            @JsonProperty("last_activity_date") OffsetDateTime lastActivityDate,
            @JsonProperty("body") String body,
            Owner owner) {}

    public record Owner(@JsonProperty("display_name") String displayName) {}
}
