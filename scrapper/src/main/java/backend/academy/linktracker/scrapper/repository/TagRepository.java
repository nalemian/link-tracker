package backend.academy.linktracker.scrapper.repository;

import java.util.List;

public interface TagRepository {
    Long create(String name);

    void delete(String name);

    List<String> findAll();

    boolean exists(String name);
}
