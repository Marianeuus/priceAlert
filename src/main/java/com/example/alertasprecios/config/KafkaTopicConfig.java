package com.example.alertasprecios.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    // Spring crea el topic al arrancar si no existe
    @Bean
    NewTopic topicPrecios(@Value("${app.kafka.topic-precios}") String nombre) {
        return TopicBuilder.name(nombre)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
