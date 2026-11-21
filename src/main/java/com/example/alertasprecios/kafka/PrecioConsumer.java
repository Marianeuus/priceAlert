package com.example.alertasprecios.kafka;

import com.example.alertasprecios.domain.CambioPrecio;
import com.example.alertasprecios.service.ProcesadorPrecios;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PrecioConsumer {

    private static final Logger log = LoggerFactory.getLogger(PrecioConsumer.class);

    private final ProcesadorPrecios procesador;

    public PrecioConsumer(ProcesadorPrecios procesador) {
        this.procesador = procesador;
    }

    @KafkaListener(topics = "${app.kafka.topic-precios}")
    public void recibir(ConsumerRecord<String, CambioPrecio> mensaje) {
        CambioPrecio cambio = mensaje.value();
        log.info("Recibido cambio de {} ({} -> {}) [{}-{} offset {}]",
                cambio.productoId(), cambio.precioAnterior(), cambio.precioNuevo(),
                mensaje.topic(), mensaje.partition(), mensaje.offset());

        procesador.procesar(cambio, mensaje.topic(), mensaje.partition(), mensaje.offset());
    }
}
