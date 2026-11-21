package com.example.alertasprecios.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    // Spring crea los topics al arrancar si no existen
    @Bean
    NewTopic topicPrecios(@Value("${app.kafka.topic-precios}") String nombre) {
        return TopicBuilder.name(nombre)
                .partitions(3)
                .replicas(1)
                .build();
    }

    // Dead letter topic: aquí van los mensajes que no se pueden procesar.
    // Debe tener al menos las mismas particiones que el topic original.
    @Bean
    NewTopic topicPreciosDlt(@Value("${app.kafka.topic-precios}") String nombre) {
        return TopicBuilder.name(nombre + ".DLT")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
