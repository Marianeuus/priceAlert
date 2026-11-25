package com.example.alertasprecios.service;

import com.example.alertasprecios.domain.CambioPrecio;
import com.example.alertasprecios.domain.DetectorAlertas;
import com.example.alertasprecios.persistence.AlertaEntity;
import com.example.alertasprecios.persistence.AlertaRepository;
import com.example.alertasprecios.persistence.CambioPrecioEntity;
import com.example.alertasprecios.persistence.CambioPrecioRepository;
import com.example.alertasprecios.persistence.MensajeProcesadoEntity;
import com.example.alertasprecios.persistence.MensajeProcesadoRepository;
import com.example.alertasprecios.persistence.ObjetivoPrecioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProcesadorPrecios {

    private static final Logger log = LoggerFactory.getLogger(ProcesadorPrecios.class);

    private final CambioPrecioRepository cambios;
    private final AlertaRepository alertas;
    private final MensajeProcesadoRepository procesados;
    private final ObjetivoPrecioRepository objetivos;
    private final double umbral;

    public ProcesadorPrecios(CambioPrecioRepository cambios,
                             AlertaRepository alertas,
                             MensajeProcesadoRepository procesados,
                             ObjetivoPrecioRepository objetivos,
                             @Value("${app.alertas.umbral-porcentaje}") double umbral) {
        this.cambios = cambios;
        this.alertas = alertas;
        this.procesados = procesados;
        this.objetivos = objetivos;
        this.umbral = umbral;
    }

    /**
     * Kafka garantiza "al menos una vez": un mensaje puede llegar repetido
     * (por ejemplo, si la app cae después de guardar pero antes de confirmar el offset).
     * Por eso registramos la huella del mensaje (topic + partición + offset) en la
     * MISMA transacción que el resto de cambios: o se guarda todo, o nada.
     */
    @Transactional
    public void procesar(CambioPrecio cambio, String topic, int particion, long offset) {
        if (procesados.existsByTopicAndParticionAndOffsetKafka(topic, particion, offset)) {
            log.warn("Mensaje duplicado ignorado ({}-{} offset {})", topic, particion, offset);
            return;
        }
        procesados.save(MensajeProcesadoEntity.de(topic, particion, offset));

        cambios.save(CambioPrecioEntity.desde(cambio));

        // 1) Alerta por variación brusca del precio
        DetectorAlertas.evaluar(cambio, umbral).ifPresent(alerta -> {
            alertas.save(AlertaEntity.desde(alerta));
            log.info("ALERTA generada: {}", alerta.descripcion());
        });

        // 2) Alerta por precio objetivo: solo la primera vez que se alcanza
        objetivos.findByProductoId(cambio.productoId())
                .filter(objetivo -> !objetivo.isAlcanzado())
                .ifPresent(objetivo ->
                        DetectorAlertas.evaluarObjetivo(cambio, objetivo.getPrecioObjetivo()).ifPresent(alerta -> {
                            // La entidad está gestionada: el cambio se guarda al cerrar la transacción
                            objetivo.marcarAlcanzado();
                            alertas.save(AlertaEntity.desde(alerta));
                            log.info("ALERTA generada: {}", alerta.descripcion());
                        }));
    }
}
