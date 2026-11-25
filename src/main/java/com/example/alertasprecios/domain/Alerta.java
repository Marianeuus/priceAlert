package com.example.alertasprecios.domain;

/** Tipos de alerta posibles: la sealed interface limita las implementaciones. */
public sealed interface Alerta permits BajadaImportante, SubidaImportante, ObjetivoAlcanzado {

    CambioPrecio cambio();

    /** Código que se guarda en base de datos y se devuelve por la API. */
    String tipo();

    default String descripcion() {
        // Pattern matching con instanceof (Java 16+)
        if (this instanceof BajadaImportante b) {
            return "BAJADA de %.1f%% en %s".formatted(b.cambio().variacionPorcentaje(), b.cambio().nombre());
        } else if (this instanceof SubidaImportante s) {
            return "SUBIDA de %.1f%% en %s".formatted(s.cambio().variacionPorcentaje(), s.cambio().nombre());
        } else if (this instanceof ObjetivoAlcanzado o) {
            return "OBJETIVO alcanzado en %s: precio %s (objetivo %s)"
                    .formatted(o.cambio().nombre(), o.cambio().precioNuevo(), o.precioObjetivo());
        }
        return "Alerta";
    }
}
