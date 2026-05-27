package backend.academy.linktracker.ai.configuration;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;

@Configuration
@RequiredArgsConstructor
public class KafkaTopicConfig {
    private final AiAgentProperties properties;

    @Bean
    public KafkaAdmin.NewTopics aiAgentTopics() {
        AiAgentProperties.Kafka kafka = properties.kafka();
        return new KafkaAdmin.NewTopics(
                new NewTopic(kafka.rawTopic(), kafka.partitions(), kafka.replicas()),
                new NewTopic(kafka.processedTopic(), kafka.partitions(), kafka.replicas()),
                new NewTopic(kafka.dlqTopic(), kafka.partitions(), kafka.replicas()),
                new NewTopic(kafka.processedTopic() + ".DLQ", kafka.partitions(), kafka.replicas()));
    }
}
