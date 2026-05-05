package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.access-type", havingValue = "SQL")
public class SqlLinkRepository implements LinkRepository {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean isTracked(Long chatId, URI link) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM link_chat lc
                JOIN links l ON lc.link_id = l.id
                WHERE lc.chat_id = ? AND l.url = ?
            """, Integer.class, chatId, link.toString());

        return count != null && count > 0;
    }

    @Transactional
    @Override
    public LinkEntity save(Long chatId, URI link, List<String> tags) {
        Long linkId = jdbcTemplate.queryForObject("""
                INSERT INTO links(url, last_updated)
                VALUES (?, NOW())
                ON CONFLICT (url) DO UPDATE SET url = EXCLUDED.url
                RETURNING id
            """, Long.class, link.toString());

        jdbcTemplate.update("""
                INSERT INTO link_chat(chat_id, link_id)
                VALUES (?, ?)
                ON CONFLICT DO NOTHING
            """, chatId, linkId);

        for (String tag : tags) {
            Long tagId = jdbcTemplate.queryForObject("""
                    INSERT INTO tags(name)
                    VALUES (?)
                    ON CONFLICT (name) DO UPDATE SET name = EXCLUDED.name
                    RETURNING id
                """, Long.class, tag);

            jdbcTemplate.update("""
                    INSERT INTO link_tag(chat_id, link_id, tag_id)
                    VALUES (?, ?, ?)
                    ON CONFLICT DO NOTHING
                """, chatId, linkId, tagId);
        }
        return new LinkEntity(linkId, chatId, link, tags, null);
    }

    @Transactional
    @Override
    public LinkEntity remove(Long chatId, URI link) {
        List<LinkEntity> found = jdbcTemplate.query(
                """
                    SELECT l.id, l.url, l.last_updated
                    FROM links l
                    JOIN link_chat lc ON lc.link_id = l.id
                    WHERE lc.chat_id = ? AND l.url = ?
                """,
                (resultSet, rowNum) -> {
                    Long linkId = resultSet.getLong("id");
                    return new LinkEntity(
                            linkId,
                            chatId,
                            URI.create(resultSet.getString("url")),
                            findTags(chatId, linkId),
                            toOffsetDateTime(resultSet.getTimestamp("last_updated")));
                },
                chatId,
                link.toString());

        if (found.isEmpty()) {
            throw new IllegalStateException("Link not found: " + link);
        }
        LinkEntity removed = found.getFirst();
        Long linkId = removed.id();
        jdbcTemplate.update("""
                DELETE FROM link_chat
                WHERE chat_id = ? AND link_id = ?
            """, chatId, linkId);

        jdbcTemplate.update("""
                DELETE FROM links
                WHERE id = ?
                  AND NOT EXISTS (
                      SELECT 1 FROM link_chat WHERE link_id = ?
                  )
            """, linkId, linkId);

        jdbcTemplate.update("""
                DELETE FROM tags
                WHERE NOT EXISTS (
                    SELECT 1 FROM link_tag lt WHERE lt.tag_id = tags.id
                )
            """);
        return removed;
    }

    @Override
    public List<LinkEntity> findUserLinks(Long chatId) {
        return jdbcTemplate.query(
                """
                    SELECT l.id, l.url, l.last_updated
                    FROM links l
                    JOIN link_chat lc ON l.id = lc.link_id
                    WHERE lc.chat_id = ?
                """,
                (resultSet, rowNum) -> {
                    Long linkId = resultSet.getLong("id");
                    return new LinkEntity(
                            linkId,
                            chatId,
                            URI.create(resultSet.getString("url")),
                            findTags(chatId, linkId),
                            toOffsetDateTime(resultSet.getTimestamp("last_updated")));
                },
                chatId);
    }

    @Override
    public void removeAll(Long chatId) {
        jdbcTemplate.update("""
                DELETE FROM link_chat
                WHERE chat_id = ?
            """, chatId);

        jdbcTemplate.update("""
                DELETE FROM links
                WHERE NOT EXISTS (
                    SELECT 1 FROM link_chat WHERE link_id = links.id
                )
            """);

        jdbcTemplate.update("""
                DELETE FROM tags
                WHERE NOT EXISTS (
                    SELECT 1 FROM link_tag lt WHERE lt.tag_id = tags.id
                )
            """);
    }

    @Override
    public List<LinkEntity> findAllLinks() {
        return jdbcTemplate.query("""
                SELECT lc.chat_id, l.id, l.url, l.last_updated
                FROM link_chat lc
                JOIN links l ON lc.link_id = l.id
            """, (resultSet, rowNum) -> {
            Long chatId = resultSet.getLong("chat_id");
            Long linkId = resultSet.getLong("id");
            return new LinkEntity(
                    linkId,
                    chatId,
                    URI.create(resultSet.getString("url")),
                    findTags(chatId, linkId),
                    toOffsetDateTime(resultSet.getTimestamp("last_updated")));
        });
    }

    @Override
    public void updateLastUpdated(Long chatId, URI link, OffsetDateTime time) {
        jdbcTemplate.update("""
                UPDATE links
                SET last_updated = ?
                WHERE url = ?
            """, Timestamp.from(time.toInstant()), link.toString());
    }

    @Override
    public List<TrackedLink> findTrackedLinksBatch(int limit, int offset) {
        return jdbcTemplate.query(
                """
                    SELECT l.id,
                           l.url,
                           l.last_updated,
                           array_agg(lc.chat_id) AS chat_ids
                    FROM links l
                    JOIN link_chat lc ON lc.link_id = l.id
                    GROUP BY l.id, l.url, l.last_updated
                    ORDER BY l.id
                    LIMIT ? OFFSET ?
                """,
                (resultSet, rowNum) -> {
                    Long id = resultSet.getLong("id");
                    URI url = URI.create(resultSet.getString("url"));
                    OffsetDateTime lastUpdated = toOffsetDateTime(resultSet.getTimestamp("last_updated"));
                    Long[] chatArray = (Long[]) resultSet.getArray("chat_ids").getArray();
                    return new TrackedLink(id, url, lastUpdated, Arrays.asList(chatArray));
                },
                limit,
                offset);
    }

    private List<String> findTags(Long chatId, Long linkId) {
        return jdbcTemplate.query("""
                SELECT t.name
                FROM link_tag lt
                JOIN tags t ON lt.tag_id = t.id
                WHERE lt.chat_id = ? AND lt.link_id = ?
                ORDER BY t.name
            """, (resultSet, rowNum) -> resultSet.getString("name"), chatId, linkId);
    }

    private OffsetDateTime toOffsetDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }
}
