package com.example.alertasprecios.domain;

import java.math.BigDecimal;

/** El precio ha llegado al objetivo fijado por el usuario (o ha bajado de él). */
public record ObjetivoAlcanzado(CambioPrecio cambio, BigDecimal precioObjetivo) implements Alerta {

    @Override
    public String tipo() {
        return "OBJETIVO_ALCANZADO";
    }
}
