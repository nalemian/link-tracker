package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.repository.TagRepository;
import backend.academy.linktracker.scrapper.service.exception.TagAlreadyExistsException;
import backend.academy.linktracker.scrapper.service.exception.TagNotFoundException;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "SQL")
public class SqlTagRepository implements TagRepository {

    private final JdbcTemplate jdbcTemplate;

    public SqlTagRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Long create(String name) {
        try {
            return jdbcTemplate.queryForObject("""
                INSERT INTO tags(name)
                VALUES (?)
                RETURNING id
            """, Long.class, name);
        } catch (DuplicateKeyException e) {
            throw new TagAlreadyExistsException(name);
        }
    }

    @Override
    public void delete(String name) {
        int rows = jdbcTemplate.update("""
            DELETE FROM tags WHERE name = ?
        """, name);
        if (rows == 0) {
            throw new TagNotFoundException(name);
        }
    }

    @Override
    public List<String> findAll() {
        return jdbcTemplate.query("""
            SELECT name FROM tags
        """, (resultSet, rowNum) -> resultSet.getString("name"));
    }

    @Override
    public boolean exists(String name) {
        Integer count = jdbcTemplate.queryForObject("""
            SELECT COUNT(*) FROM tags WHERE name = ?
        """, Integer.class, name);
        return count != null && count > 0;
    }
}
