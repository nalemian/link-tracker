package backend.academy.linktracker.bot.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.kafka")
public record KafkaProperties(String topic, String avroTopic, Boolean useAvro, String schemaRegistryUrl, Retry retry) {
    public record Retry(Integer attempts, Long delayMs) {}
}
