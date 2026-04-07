package backend.academy.linktracker.bot.configuration.properties;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.clients.scrapper")
@Getter
@Setter
@Validated
public class ScrapperClientProperties {

    @NotEmpty
    private String baseUrl;
}
