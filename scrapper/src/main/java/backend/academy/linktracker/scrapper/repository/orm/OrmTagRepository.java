package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.TagRepository;
import backend.academy.linktracker.scrapper.repository.orm.entity.JpaTagEntity;
import backend.academy.linktracker.scrapper.service.exception.TagAlreadyExistsException;
import backend.academy.linktracker.scrapper.service.exception.TagNotFoundException;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "ORM")
public class OrmTagRepository implements TagRepository {
    private final JpaTagRepository jpa;

    public OrmTagRepository(JpaTagRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Long create(String name) {
        if (jpa.existsByName(name)) {
            throw new TagAlreadyExistsException(name);
        }
        JpaTagEntity entity = new JpaTagEntity();
        entity.setName(name);
        return jpa.save(entity).getId();
    }

    @Override
    public void delete(String name) {
        JpaTagEntity tag = jpa.findByName(name).orElseThrow(() -> new TagNotFoundException(name));
        jpa.delete(tag);
    }

    @Override
    public List<String> findAll() {
        return jpa.findAll().stream().map(JpaTagEntity::getName).toList();
    }

    @Override
    public boolean exists(String name) {
        return jpa.existsByName(name);
    }
}
