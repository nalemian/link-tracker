package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.model.UpdateInfo;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class FormatterTest {
    /**
     * Проверяет, что превью сокращает число символов до 200
     */
    @Test
    void previewShouldBeTrimmed() {
        Formatter formatter = new Formatter();
        String text = "a".repeat(300);
        UpdateInfo info = new UpdateInfo(
                OffsetDateTime.now(), "title", "username", OffsetDateTime.now(), text, UpdateInfo.SourceType.GITHUB);
        String result = formatter.format(info);
        assertThat(result).contains("a".repeat(200));
        assertThat(result).doesNotContain("a".repeat(201));
    }

    /**
     * Проверяет, что форматтер формирует сообщение с названием, автором и превью
     */
    @Test
    void formatGithubUpdate() {
        Formatter formatter = new Formatter();
        UpdateInfo info = new UpdateInfo(
                OffsetDateTime.now(),
                "Test title",
                "name",
                OffsetDateTime.now(),
                "description",
                UpdateInfo.SourceType.GITHUB);
        String result = formatter.format(info);
        assertThat(result)
                .contains("GitHub")
                .contains("Test title")
                .contains("name")
                .contains("description");
    }

    /**
     * Проверяет, что сообщение содержит текст вопроса, имя пользователя, время создания и превью ответа
     */
    @Test
    void formatStackoverflowUpdate() {
        Formatter formatter = new Formatter();
        UpdateInfo info = new UpdateInfo(
                OffsetDateTime.now(),
                "Some question",
                "Arthur Pirozhkov",
                OffsetDateTime.now(),
                "answer",
                UpdateInfo.SourceType.STACKOVERFLOW);
        String result = formatter.format(info);
        assertThat(result)
                .contains("StackOverflow")
                .contains("Some question")
                .contains("Arthur Pirozhkov")
                .contains("answer");
    }
}
