package com.example.alertasprecios.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class DetectorAlertasTest {

    private CambioPrecio cambio(String anterior, String nuevo) {
        return new CambioPrecio("p1", "Leche entera 1L",
                new BigDecimal(anterior), new BigDecimal(nuevo), Instant.now());
    }

    @Test
    void bajadaMayorAlUmbralGeneraAlertaDeBajada() {
        var alerta = DetectorAlertas.evaluar(cambio("1.00", "0.80"), 10);
        assertTrue(alerta.isPresent());
        assertInstanceOf(BajadaImportante.class, alerta.get());
    }

    @Test
    void subidaMayorAlUmbralGeneraAlertaDeSubida() {
        var alerta = DetectorAlertas.evaluar(cambio("1.00", "1.20"), 10);
        assertInstanceOf(SubidaImportante.class, alerta.orElseThrow());
    }

    @Test
    void variacionPequenaNoGeneraAlerta() {
        assertTrue(DetectorAlertas.evaluar(cambio("1.00", "1.05"), 10).isEmpty());
    }

    @Test
    void precioInvalidoLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> cambio("1.00", "0"));
    }
}
