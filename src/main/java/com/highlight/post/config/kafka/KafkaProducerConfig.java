package com.highlight.post.config.kafka;

import com.admin.service.dto.ReportDto;
import com.spordee.authentication.controller.request.Notification.NotificationRequestDto;
import com.spordee.user.dto.request.PostCount;
import com.spordee.user.entity.notification.FollowersDto;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaProducerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    private Map<String, Object> producerProps() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        return props;
    }

    @Bean
    public ProducerFactory<String, NotificationRequestDto> postProducerFactory() {
        return new DefaultKafkaProducerFactory<>(producerProps());
    }

    @Bean
    public KafkaTemplate<String, NotificationRequestDto> kafkaTemplateNotification() {
        return new KafkaTemplate<>(postProducerFactory());
    }

    @Bean
    public ProducerFactory<String, PostCount> postCountProducerFactory() {
        return new DefaultKafkaProducerFactory<>(producerProps());
    }

    @Bean
    public KafkaTemplate<String, PostCount> kafkaTemplatePostCount() {
        return new KafkaTemplate<>(postCountProducerFactory());
    }

    @Bean
    public ProducerFactory<String, FollowersDto> postFollowersProducerFactory() {
        return new DefaultKafkaProducerFactory<>(producerProps());
    }

    @Bean
    public KafkaTemplate<String, FollowersDto> kafkaTemplatePostFollowers() {
        return new KafkaTemplate<>(postFollowersProducerFactory());
    }

    @Bean
    public ProducerFactory<String, ReportDto> reportProducerFactory() {
        return new DefaultKafkaProducerFactory<>(producerProps());
    }

    @Bean
    public KafkaTemplate<String, ReportDto> kafkaTemplateReport() {
        return new KafkaTemplate<>(reportProducerFactory());
    }

    @Bean
    public ProducerFactory<String, Long> deletePostProducerFactory() {
        return new DefaultKafkaProducerFactory<>(producerProps());
    }

    @Bean
    public KafkaTemplate<String, Long> kafkaTemplateDeletePost() {
        return new KafkaTemplate<>(deletePostProducerFactory());
    }

}
