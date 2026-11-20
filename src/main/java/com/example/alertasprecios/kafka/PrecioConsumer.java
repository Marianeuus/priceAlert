package com.example.alertasprecios.kafka;

import com.example.alertasprecios.domain.CambioPrecio;
import com.example.alertasprecios.service.ProcesadorPrecios;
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
    public void recibir(CambioPrecio cambio) {
        log.info("Recibido cambio de {} ({} -> {})",
                cambio.productoId(), cambio.precioAnterior(), cambio.precioNuevo());
        procesador.procesar(cambio);
    }
}
