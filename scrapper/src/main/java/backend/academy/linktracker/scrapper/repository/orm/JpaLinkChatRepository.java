package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.orm.entity.JpaLinkChatEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.LinkChatId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaLinkChatRepository extends JpaRepository<JpaLinkChatEntity, LinkChatId> {
    boolean existsByChat_IdAndLink_Url(Long chatId, String url);

    List<JpaLinkChatEntity> findAllByChat_Id(Long chatId);

    List<JpaLinkChatEntity> findAllByLink_Id(Long linkId);

    void deleteByChat_IdAndLink_Id(Long chatId, Long linkId);

    void deleteByChat_Id(Long chatId);
}
