package backend.academy.linktracker.scrapper.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.IntegrationTestContainers;
import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.service.ChatService;
import backend.academy.linktracker.scrapper.service.LinkService;
import backend.academy.linktracker.scrapper.service.exception.LinkAlreadyTrackedException;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
public class DatabaseIntegrationTest extends IntegrationTestContainers {

    @Autowired
    ChatService chatService;

    @Autowired
    LinkService linkService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void migrationShouldCreateTables() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'chats'", Integer.class);
        assertThat(count).isEqualTo(1);
    }

    @Test
    void addLinkShouldSaveInDb() {
        chatService.registerChat(1L);
        linkService.addLink(1L, URI.create("https://github.com/test/repo"), List.of("tag"));
        List<LinkEntity> links = linkService.showLinks(1L);
        assertThat(links).hasSize(1);
    }

    @Test
    void removeLinkShouldDeleteFromDb() {
        chatService.registerChat(2L);
        URI uri = URI.create("https://github.com/test/repo");
        linkService.addLink(2L, uri, List.of());
        linkService.removeLink(2L, uri);
        assertThat(linkService.showLinks(2L)).isEmpty();
    }

    @Test
    void duplicateShouldThrowException() {
        chatService.registerChat(3L);
        URI uri = URI.create("https://github.com/test/repo");
        linkService.addLink(3L, uri, List.of());
        assertThatThrownBy(() -> linkService.addLink(3L, uri, List.of()))
                .isInstanceOf(LinkAlreadyTrackedException.class);
    }
}
