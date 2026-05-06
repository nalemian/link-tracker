package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.configuration.properties.KafkaProperties;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;

@Configuration
@RequiredArgsConstructor
public class KafkaTopicConfig {
    private final KafkaProperties kafkaProperties;

    @ConditionalOnProperty(name = "app.message-transport", havingValue = "kafka")
    @Bean
    public KafkaAdmin.NewTopics topics() {
        return new KafkaAdmin.NewTopics(
                new NewTopic(kafkaProperties.topic(), kafkaProperties.partitions(), kafkaProperties.replicas()),
                new NewTopic(kafkaProperties.avroTopic(), kafkaProperties.partitions(), kafkaProperties.replicas()),
                new NewTopic(
                        kafkaProperties.topic() + ".DLQ", kafkaProperties.partitions(), kafkaProperties.replicas()),
                new NewTopic(
                        kafkaProperties.avroTopic() + ".DLQ",
                        kafkaProperties.partitions(),
                        kafkaProperties.replicas()));
    }
}
