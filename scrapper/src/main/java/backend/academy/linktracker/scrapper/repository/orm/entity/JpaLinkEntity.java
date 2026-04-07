package backend.academy.linktracker.scrapper.repository.orm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Setter;

@Entity
@Table(name = "links")
public class JpaLinkEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "url", nullable = false, unique = true)
    private String url;

    @Setter
    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    public JpaLinkEntity() {}

    public JpaLinkEntity(String url, LocalDateTime lastUpdated) {
        this.url = url;
        this.lastUpdated = lastUpdated;
    }

    public Long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }
}
