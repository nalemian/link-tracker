package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.repository.TagRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class TagService {
    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    public Long createTag(String name) {
        return tagRepository.create(name);
    }

    public void deleteTag(String name) {
        tagRepository.delete(name);
    }

    public List<String> getAllTags() {
        return tagRepository.findAll();
    }
}
