package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.orm.entity.JpaLinkTagEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.LinkTagId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaLinkTagRepository extends JpaRepository<JpaLinkTagEntity, LinkTagId> {
    List<JpaLinkTagEntity> findAllByChat_IdAndLink_Id(Long chatId, Long linkId);

    boolean existsByTag_Id(Long tagId);

    void deleteByChat_IdAndLink_Id(Long chatId, Long linkId);
}
