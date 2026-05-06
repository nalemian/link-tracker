package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import backend.academy.linktracker.bot.client.exception.ValidationException;
import backend.academy.linktracker.bot.configuration.properties.KafkaProperties;
import backend.academy.linktracker.kafka.avro.LinkUpdateEvent;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroDeserializerConfig;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerConfig {

    @Bean
    public ConsumerFactory<String, LinkUpdate> kafkaConsumerFactory(
            KafkaConnectionDetails kafkaConnectionDetails,
            @Value("${spring.kafka.consumer.group-id}") String groupId,
            @Value("${spring.kafka.consumer.auto-offset-reset:earliest}") String autoOffsetReset) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaConnectionDetails.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, autoOffsetReset);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, LinkUpdate.class.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, LinkUpdate> kafkaListenerContainerFactory(
            @Qualifier("kafkaConsumerFactory") ConsumerFactory<String, LinkUpdate> consumerFactory,
            @Qualifier("kafkaTemplate") KafkaTemplate<String, LinkUpdate> kafkaTemplate,
            KafkaProperties kafkaProperties,
            @Value("${spring.kafka.listener.auto-startup:true}") boolean autoStartup) {
        ConcurrentKafkaListenerContainerFactory<String, LinkUpdate> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(jsonErrorHandler(kafkaTemplate, kafkaProperties));
        factory.setAutoStartup(autoStartup);
        return factory;
    }

    @Bean
    @ConditionalOnProperty(name = "app.kafka.use-avro", havingValue = "true")
    public ConsumerFactory<String, LinkUpdateEvent> avroConsumerFactory(
            KafkaConnectionDetails kafkaConnectionDetails,
            @Value("${spring.kafka.consumer.group-id}") String groupId,
            KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaConnectionDetails.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId + "-avro");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaAvroDeserializer.class);
        props.put("schema.registry.url", kafkaProperties.schemaRegistryUrl());
        props.put(KafkaAvroDeserializerConfig.SPECIFIC_AVRO_READER_CONFIG, true);
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    @ConditionalOnProperty(name = "app.kafka.use-avro", havingValue = "true")
    public ConcurrentKafkaListenerContainerFactory<String, LinkUpdateEvent> avroKafkaListenerContainerFactory(
            @Qualifier("avroConsumerFactory") ConsumerFactory<String, LinkUpdateEvent> consumerFactory,
            @Qualifier("avroKafkaTemplate") KafkaTemplate<String, Object> kafkaTemplate,
            KafkaProperties kafkaProperties,
            @Value("${spring.kafka.listener.auto-startup:true}") boolean autoStartup) {
        ConcurrentKafkaListenerContainerFactory<String, LinkUpdateEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(avroErrorHandler(kafkaTemplate, kafkaProperties));
        factory.setAutoStartup(autoStartup);
        return factory;
    }

    private DefaultErrorHandler jsonErrorHandler(
            KafkaTemplate<String, LinkUpdate> kafkaTemplate, KafkaProperties kafkaProperties) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, exception) -> new TopicPartition(kafkaProperties.topic() + ".DLQ", record.partition()));
        return errorHandler(recoverer, kafkaProperties);
    }

    private DefaultErrorHandler avroErrorHandler(
            KafkaTemplate<String, Object> kafkaTemplate, KafkaProperties kafkaProperties) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, exception) -> new TopicPartition(kafkaProperties.avroTopic() + ".DLQ", record.partition()));
        return errorHandler(recoverer, kafkaProperties);
    }

    private DefaultErrorHandler errorHandler(DeadLetterPublishingRecoverer recoverer, KafkaProperties kafkaProperties) {
        int attempts = Math.max(kafkaProperties.retry().attempts(), 1);
        long interval = kafkaProperties.retry().delayMs();
        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, new FixedBackOff(interval, attempts - 1L));
        errorHandler.addNotRetryableExceptions(ValidationException.class, DeserializationException.class);
        return errorHandler;
    }
}
