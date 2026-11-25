package com.example.alertasprecios.domain;

import java.math.BigDecimal;
import java.util.Optional;

/** Lógica pura de negocio (sin Spring): fácil de testear. */
public final class DetectorAlertas {

    private DetectorAlertas() {
    }

    /** Alerta si el precio varía más que el umbral (en %), hacia arriba o hacia abajo. */
    public static Optional<Alerta> evaluar(CambioPrecio cambio, double umbralPorcentaje) {
        double variacion = cambio.variacionPorcentaje();
        if (variacion <= -umbralPorcentaje) {
            return Optional.of(new BajadaImportante(cambio));
        }
        if (variacion >= umbralPorcentaje) {
            return Optional.of(new SubidaImportante(cambio));
        }
        return Optional.empty();
    }

    /** Alerta si el nuevo precio es igual o inferior al precio objetivo. */
    public static Optional<Alerta> evaluarObjetivo(CambioPrecio cambio, BigDecimal precioObjetivo) {
        if (cambio.precioNuevo().compareTo(precioObjetivo) <= 0) {
            return Optional.of(new ObjetivoAlcanzado(cambio, precioObjetivo));
        }
        return Optional.empty();
    }
}
