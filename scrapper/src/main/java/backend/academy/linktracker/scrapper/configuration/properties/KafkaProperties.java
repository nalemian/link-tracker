package backend.academy.linktracker.scrapper.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.kafka")
public record KafkaProperties(
        String topic,
        String avroTopic,
        Integer partitions,
        Short replicas,
        Boolean useAvro,
        String schemaRegistryUrl,
        Outbox outbox) {
    public record Outbox(boolean enabled, int batchSize, long publishTimeoutMs) {}
}
