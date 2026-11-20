package com.example.alertasprecios.domain;

import java.util.Optional;

/** Lógica pura de negocio (sin Spring): fácil de testear. */
public final class DetectorAlertas {

    private DetectorAlertas() {
    }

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
}
