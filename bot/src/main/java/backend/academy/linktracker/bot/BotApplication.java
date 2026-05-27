package backend.academy.linktracker.bot;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication(scanBasePackages = {"backend.academy.linktracker.bot", "backend.academy.linktracker.commons"})
@ConfigurationPropertiesScan(basePackages = {"backend.academy.linktracker.bot", "backend.academy.linktracker.commons"})
@Slf4j
@EnableKafka
public class BotApplication {
    /**
     * Точка входа в приложение бота LinkTracker.
     * Запускает Spring контекст, обработчик обновлений и автоматическую настройку меню команд.
     */
    public static void main(String[] args) {
        log.info("Starting LinkTracker Bot");
        SpringApplication.run(BotApplication.class, args);
    }
}
