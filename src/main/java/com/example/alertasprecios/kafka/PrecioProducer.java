package com.example.alertasprecios.kafka;

import com.example.alertasprecios.domain.CambioPrecio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class PrecioProducer {

    private static final Logger log = LoggerFactory.getLogger(PrecioProducer.class);

    private final KafkaTemplate<String, CambioPrecio> kafkaTemplate;
    private final String topic;

    public PrecioProducer(KafkaTemplate<String, CambioPrecio> kafkaTemplate,
                          @Value("${app.kafka.topic-precios}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publicar(CambioPrecio cambio) {
        // La clave es el productoId: los cambios de un mismo producto
        // van siempre a la misma partición y mantienen el orden.
        kafkaTemplate.send(topic, cambio.productoId(), cambio)
                .whenComplete((resultado, error) -> {
                    if (error != null) {
                        log.error("Error publicando {}", cambio.productoId(), error);
                    } else {
                        var meta = resultado.getRecordMetadata();
                        log.info("Publicado {} en {}-{} offset {}",
                                cambio.productoId(), meta.topic(), meta.partition(), meta.offset());
                    }
                });
    }
}
