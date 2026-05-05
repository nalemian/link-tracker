package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.model.UpdateInfo;
import org.springframework.stereotype.Component;

@Component
public class Formatter {
    public String format(UpdateInfo info) {
        return switch (info.source()) {
            case GITHUB -> formatGithub(info);
            case STACKOVERFLOW -> formatStackoverflow(info);
        };
    }

    private String formatGithub(UpdateInfo info) {
        return String.format(
                "New GitHub update%n" + "PR/Issue: %s%n" + "Author: %s%n" + "Created: %s%n%n" + "%s",
                info.title(), info.username(), info.createdAt(), preview(info.content()));
    }

    private String formatStackoverflow(UpdateInfo info) {
        return String.format(
                "New StackOverflow update%n" + "Question: %s%n" + "User: %s%n" + "Created: %s%n%n" + "%s",
                info.title(), info.username(), info.createdAt(), preview(info.content()));
    }

    private String preview(String text) {
        if (text == null) return "";
        return text.length() <= 200 ? text : text.substring(0, 200);
    }
}
