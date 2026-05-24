package backend.academy.linktracker.scrapper.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.IntegrationTestContainers;
import backend.academy.linktracker.scrapper.repository.TagRepository;
import backend.academy.linktracker.scrapper.service.exception.TagAlreadyExistsException;
import backend.academy.linktracker.scrapper.service.exception.TagNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
public class TagRepositoryIntegrationTest extends IntegrationTestContainers {

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void createTag() {
        Long id = tagRepository.create("java");
        assertThat(id).isNotNull();
        assertThat(tagRepository.exists("java")).isTrue();
    }

    @Test
    void createDuplicateTagThrowException() {
        tagRepository.create("java");
        assertThatThrownBy(() -> tagRepository.create("java")).isInstanceOf(TagAlreadyExistsException.class);
    }

    @Test
    void deleteTag() {
        tagRepository.create("java");
        tagRepository.delete("java");
        assertThat(tagRepository.exists("java")).isFalse();
    }

    @Test
    void deleteNotExistingTagThrowException() {
        assertThatThrownBy(() -> tagRepository.delete("java")).isInstanceOf(TagNotFoundException.class);
    }

    @Test
    void findAllTags() {
        tagRepository.create("java");
        tagRepository.create("tbank");
        List<String> tags = tagRepository.findAll();
        assertThat(tags).containsExactlyInAnyOrder("java", "tbank");
    }
}
