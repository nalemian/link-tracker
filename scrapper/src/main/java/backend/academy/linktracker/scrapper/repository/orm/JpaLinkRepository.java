package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.orm.entity.JpaLinkEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JpaLinkRepository extends JpaRepository<JpaLinkEntity, Long> {
    Optional<JpaLinkEntity> findByUrl(String url);

    @Query("SELECT l FROM JpaLinkEntity l WHERE EXISTS "
            + "(SELECT lc FROM JpaLinkChatEntity lc WHERE lc.link = l) ORDER BY l.id")
    Page<JpaLinkEntity> findAllTracked(Pageable pageable);
}
