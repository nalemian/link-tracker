package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.orm.entity.JpaChatEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.access-type", havingValue = "ORM")
public class OrmChatRepository implements ChatRepository {

    private final JpaChatRepository jpaChatRepository;

    @Override
    public boolean exists(Long chatId) {
        return jpaChatRepository.existsById(chatId);
    }

    @Override
    public void add(Long chatId) {
        jpaChatRepository.save(new JpaChatEntity(chatId));
    }

    @Override
    public void remove(Long chatId) {
        jpaChatRepository.deleteById(chatId);
    }
}
