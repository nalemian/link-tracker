package backend.academy.linktracker.scrapper;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(
        scanBasePackages = {"backend.academy.linktracker.scrapper", "backend.academy.linktracker.commons"})
@ConfigurationPropertiesScan(
        basePackages = {"backend.academy.linktracker.scrapper", "backend.academy.linktracker.commons"})
@EnableScheduling
public class ScrapperApplication {

    static void main(String[] args) {
        SpringApplication.run(ScrapperApplication.class, args);
    }
}
