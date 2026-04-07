package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.orm.entity.JpaTagEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaTagRepository extends JpaRepository<JpaTagEntity, Long> {
    Optional<JpaTagEntity> findByName(String name);

    boolean existsByName(String name);
}
