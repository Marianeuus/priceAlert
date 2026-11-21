package com.example.alertasprecios.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaErrorHandlingConfig {

    /**
     * Si procesar un mensaje falla: se reintenta 3 veces con 1 segundo de espera y,
     * si sigue fallando, se envía al topic "precios.DLT" para no bloquear el consumo.
     * Los mensajes que ni siquiera se pueden deserializar van directos al DLT, sin reintentos.
     * Spring Boot aplica automáticamente este bean a los @KafkaListener.
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> jsonTemplate,
                                          ProducerFactory<Object, Object> producerFactory) {

        // Para los mensajes malformados se republican los bytes originales tal cual
        var bytesTemplate = new KafkaTemplate<>(producerFactory,
                Map.<String, Object>of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class));

        var plantillas = new LinkedHashMap<Class<?>, KafkaOperations<?, ?>>();
        plantillas.put(byte[].class, bytesTemplate);
        plantillas.put(Object.class, jsonTemplate);

        var recoverer = new DeadLetterPublishingRecoverer(plantillas);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
    }
}
