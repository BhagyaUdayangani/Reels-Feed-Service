package com.highlight.post.config.kafka;

import com.admin.service.dto.FlaggedDto;
import com.spordee.searchengineservice.dto.request.register.UpdateBlockedUsers;
import com.spordee.user.dto.request.AdminDeleteRequest;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.converter.StringJsonMessageConverter;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.Map;

@EnableKafka
@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    /**
     * Common Kafka consumer configuration properties.
     *
     * @return a map of Kafka consumer properties
     */
    private Map<String, Object> commonConsumerProps() {
        return Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG, groupId,
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class,
                ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, StringDeserializer.class,
                ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class,
                JsonDeserializer.TRUSTED_PACKAGES, "*"
        );
    }

    /**
     * Consumer factory for user service.
     *
     * @return a configured ConsumerFactory
     */
    @Bean
    public ConsumerFactory<String, String> userServiceConsumerFactory() {
        return new DefaultKafkaConsumerFactory<>(commonConsumerProps());
    }

    /**
     * Kafka listener container factory for user service.
     *
     * @return a configured ConcurrentKafkaListenerContainerFactory
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> userServiceIdKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(userServiceConsumerFactory());
        factory.setBatchListener(true);
        factory.setRecordMessageConverter(new StringJsonMessageConverter());
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, FlaggedDto> unBlockConsumerFactory() {
        return new DefaultKafkaConsumerFactory<>(commonConsumerProps());
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, FlaggedDto> unBlockKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, FlaggedDto> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(unBlockConsumerFactory());
        factory.setBatchListener(true);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, AdminDeleteRequest> deleteRequestConsumerFactory() {
        return new DefaultKafkaConsumerFactory<>(commonConsumerProps());
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, AdminDeleteRequest> deleteKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, AdminDeleteRequest> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(deleteRequestConsumerFactory());
        factory.setBatchListener(true);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, UpdateBlockedUsers> deleteUserConsumerFactory() {
        return new DefaultKafkaConsumerFactory<>(commonConsumerProps());
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, UpdateBlockedUsers> deleteUserKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, UpdateBlockedUsers> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(deleteUserConsumerFactory());
        factory.setBatchListener(true);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
        return factory;
    }
}