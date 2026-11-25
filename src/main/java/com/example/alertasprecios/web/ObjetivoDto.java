package com.example.alertasprecios.web;

import com.example.alertasprecios.persistence.ObjetivoPrecioEntity;
import java.math.BigDecimal;
import java.time.Instant;

public record ObjetivoDto(String productoId, BigDecimal precioObjetivo, boolean alcanzado, Instant actualizadoEn) {

    public static ObjetivoDto desde(ObjetivoPrecioEntity e) {
        return new ObjetivoDto(e.getProductoId(), e.getPrecioObjetivo(), e.isAlcanzado(), e.getActualizadoEn());
    }
}
