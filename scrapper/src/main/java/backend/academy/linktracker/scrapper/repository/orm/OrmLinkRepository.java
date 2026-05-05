package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.model.LinkEntity;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.repository.orm.entity.JpaChatEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.JpaLinkChatEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.JpaLinkEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.JpaLinkTagEntity;
import backend.academy.linktracker.scrapper.repository.orm.entity.JpaTagEntity;
import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.access-type", havingValue = "ORM")
public class OrmLinkRepository implements LinkRepository {

    private final JpaChatRepository jpaChatRepository;
    private final JpaLinkRepository jpaLinkRepository;
    private final JpaTagRepository jpaTagRepository;
    private final JpaLinkChatRepository jpaLinkChatRepository;
    private final JpaLinkTagRepository jpaLinkTagRepository;

    @Override
    public boolean isTracked(Long chatId, URI link) {
        return jpaLinkChatRepository.existsByChat_IdAndLink_Url(chatId, link.toString());
    }

    @Transactional
    @Override
    public LinkEntity save(Long chatId, URI link, List<String> tags) {
        JpaChatEntity chat = jpaChatRepository.getReferenceById(chatId);
        JpaLinkEntity linkEntity = jpaLinkRepository
                .findByUrl(link.toString())
                .orElseGet(() ->
                        jpaLinkRepository.save(new JpaLinkEntity(link.toString(), java.time.LocalDateTime.now())));
        jpaLinkChatRepository.save(new JpaLinkChatEntity(chat, linkEntity));
        for (String tagName : tags) {
            JpaTagEntity tag = jpaTagRepository
                    .findByName(tagName)
                    .orElseGet(() -> jpaTagRepository.save(new JpaTagEntity(tagName)));
            jpaLinkTagRepository.save(new JpaLinkTagEntity(chat, linkEntity, tag));
        }
        return toModel(chatId, linkEntity, tags);
    }

    @Transactional
    @Override
    public LinkEntity remove(Long chatId, URI link) {
        JpaLinkEntity linkEntity = jpaLinkRepository
                .findByUrl(link.toString())
                .orElseThrow(() -> new IllegalStateException("Link not found: " + link));
        List<String> tags = findTags(chatId, linkEntity.getId());
        LinkEntity removed = toModel(chatId, linkEntity, tags);
        jpaLinkChatRepository.deleteByChat_IdAndLink_Id(chatId, linkEntity.getId());
        if (jpaLinkChatRepository.findAllByLink_Id(linkEntity.getId()).isEmpty()) {
            jpaLinkRepository.delete(linkEntity);
        }
        removeUnusedTags();
        return removed;
    }

    @Override
    public List<LinkEntity> findUserLinks(Long chatId) {
        return jpaLinkChatRepository.findAllByChat_Id(chatId).stream()
                .map(linkChat -> {
                    JpaLinkEntity link = linkChat.getLink();
                    List<String> tags = findTags(chatId, link.getId());
                    return toModel(chatId, link, tags);
                })
                .toList();
    }

    @Transactional
    @Override
    public void removeAll(Long chatId) {
        List<JpaLinkChatEntity> links = jpaLinkChatRepository.findAllByChat_Id(chatId);
        jpaLinkChatRepository.deleteByChat_Id(chatId);
        for (JpaLinkChatEntity linkChat : links) {
            Long linkId = linkChat.getLink().getId();
            if (jpaLinkChatRepository.findAllByLink_Id(linkId).isEmpty()) {
                jpaLinkRepository.deleteById(linkId);
            }
        }
        removeUnusedTags();
    }

    @Override
    public List<LinkEntity> findAllLinks() {
        return jpaLinkChatRepository.findAll().stream()
                .map(linkChat -> {
                    Long chatId = linkChat.getChat().getId();
                    JpaLinkEntity link = linkChat.getLink();
                    List<String> tags = findTags(chatId, link.getId());
                    return toModel(chatId, link, tags);
                })
                .toList();
    }

    @Override
    public void updateLastUpdated(Long chatId, URI link, OffsetDateTime time) {
        jpaLinkRepository.findByUrl(link.toString()).ifPresent(linkEntity -> {
            linkEntity.setLastUpdated(time.toLocalDateTime());
            jpaLinkRepository.save(linkEntity);
        });
    }

    @Override
    public List<TrackedLink> findTrackedLinksBatch(int limit, int offset) {
        var page = PageRequest.of(offset / limit, limit);
        List<JpaLinkEntity> batch = jpaLinkRepository.findAllTracked(page).getContent();
        Map<Long, TrackedLink> map = new HashMap<>();
        for (JpaLinkEntity link : batch) {
            Long linkId = link.getId();
            List<Long> chatIds = jpaLinkChatRepository.findAllByLink_Id(linkId).stream()
                    .map(linkChat -> linkChat.getChat().getId())
                    .toList();
            map.put(
                    linkId,
                    new TrackedLink(
                            linkId,
                            URI.create(link.getUrl()),
                            link.getLastUpdated() == null
                                    ? null
                                    : link.getLastUpdated().atOffset(ZoneOffset.UTC),
                            new ArrayList<>(chatIds)));
        }
        return new ArrayList<>(map.values());
    }

    private List<String> findTags(Long chatId, Long linkId) {
        return jpaLinkTagRepository.findAllByChat_IdAndLink_Id(chatId, linkId).stream()
                .map(linkTag -> linkTag.getTag().getName())
                .sorted()
                .toList();
    }

    private void removeUnusedTags() {
        List<JpaTagEntity> allTags = jpaTagRepository.findAll();
        for (JpaTagEntity tag : allTags) {
            if (!jpaLinkTagRepository.existsByTag_Id(tag.getId())) {
                jpaTagRepository.delete(tag);
            }
        }
    }

    private LinkEntity toModel(Long chatId, JpaLinkEntity link, List<String> tags) {
        return new LinkEntity(
                link.getId(),
                chatId,
                URI.create(link.getUrl()),
                tags,
                link.getLastUpdated() == null ? null : link.getLastUpdated().atOffset(ZoneOffset.UTC));
    }
}
