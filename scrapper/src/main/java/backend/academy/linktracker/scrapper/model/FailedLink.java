package backend.academy.linktracker.scrapper.model;

import java.util.List;

public record FailedLink(Long id, String url, String error, List<Long> chatIds) {}
