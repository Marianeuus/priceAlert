package com.example.alertasprecios.service;

import com.example.alertasprecios.domain.CambioPrecio;
import com.example.alertasprecios.domain.DetectorAlertas;
import com.example.alertasprecios.persistence.AlertaEntity;
import com.example.alertasprecios.persistence.AlertaRepository;
import com.example.alertasprecios.persistence.CambioPrecioEntity;
import com.example.alertasprecios.persistence.CambioPrecioRepository;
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
    private final double umbral;

    public ProcesadorPrecios(CambioPrecioRepository cambios,
                             AlertaRepository alertas,
                             @Value("${app.alertas.umbral-porcentaje}") double umbral) {
        this.cambios = cambios;
        this.alertas = alertas;
        this.umbral = umbral;
    }

    // Una sola transacción: o se guarda el cambio y su alerta, o ninguno
    @Transactional
    public void procesar(CambioPrecio cambio) {
        cambios.save(CambioPrecioEntity.desde(cambio));

        DetectorAlertas.evaluar(cambio, umbral).ifPresent(alerta -> {
            alertas.save(AlertaEntity.desde(alerta));
            log.info("ALERTA generada: {}", alerta.descripcion());
        });
    }
}
