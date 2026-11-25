package com.example.alertasprecios.domain;

public record BajadaImportante(CambioPrecio cambio) implements Alerta {

    @Override
    public String tipo() {
        return "BAJADA";
    }
}
