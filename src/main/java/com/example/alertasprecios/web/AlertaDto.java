package com.example.alertasprecios.web;

import com.example.alertasprecios.persistence.AlertaEntity;
import java.time.Instant;

/** Lo que devuelve la API: no exponemos la entidad JPA directamente. */
public record AlertaDto(Long id, String tipo, String productoId,
                        String descripcion, double variacionPorcentaje, Instant fecha) {

    public static AlertaDto desde(AlertaEntity e) {
        return new AlertaDto(e.getId(), e.getTipo(), e.getProductoId(),
                e.getDescripcion(), e.getVariacionPorcentaje(), e.getFecha());
    }
}
