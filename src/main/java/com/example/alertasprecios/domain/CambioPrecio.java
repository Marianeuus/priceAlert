package com.example.alertasprecios.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/** Evento que viaja por Kafka: un producto cambia de precio. */
public record CambioPrecio(
        String productoId,
        String nombre,
        BigDecimal precioAnterior,
        BigDecimal precioNuevo,
        Instant fecha) {

    // Constructor compacto: validaciones del record
    public CambioPrecio {
        if (productoId == null || productoId.isBlank()) {
            throw new IllegalArgumentException("productoId obligatorio");
        }
        if (precioAnterior == null || precioAnterior.signum() <= 0
                || precioNuevo == null || precioNuevo.signum() <= 0) {
            throw new IllegalArgumentException("Los precios deben ser mayores que 0");
        }
        fecha = (fecha == null) ? Instant.now() : fecha;
    }

    /** Variación en %: negativa si baja, positiva si sube. */
    public double variacionPorcentaje() {
        return precioNuevo.subtract(precioAnterior)
                .divide(precioAnterior, 4, RoundingMode.HALF_UP)
                .doubleValue() * 100;
    }
}
