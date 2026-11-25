package com.example.alertasprecios.domain;

public record SubidaImportante(CambioPrecio cambio) implements Alerta {

    @Override
    public String tipo() {
        return "SUBIDA";
    }
}
