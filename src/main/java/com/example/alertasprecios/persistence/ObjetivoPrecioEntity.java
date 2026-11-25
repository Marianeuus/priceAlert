package com.example.alertasprecios.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "objetivos_precio")
public class ObjetivoPrecioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String productoId;
    private BigDecimal precioObjetivo;
    private boolean alcanzado;
    private Instant actualizadoEn;

    protected ObjetivoPrecioEntity() {
        // requerido por JPA
    }

    public static ObjetivoPrecioEntity nuevo(String productoId, BigDecimal precioObjetivo) {
        var e = new ObjetivoPrecioEntity();
        e.productoId = productoId;
        e.precioObjetivo = precioObjetivo;
        e.alcanzado = false;
        e.actualizadoEn = Instant.now();
        return e;
    }

    /** Cambiar el objetivo reactiva la alerta. */
    public void actualizarObjetivo(BigDecimal nuevoObjetivo) {
        this.precioObjetivo = nuevoObjetivo;
        this.alcanzado = false;
        this.actualizadoEn = Instant.now();
    }

    public void marcarAlcanzado() {
        this.alcanzado = true;
        this.actualizadoEn = Instant.now();
    }

    public Long getId() { return id; }
    public String getProductoId() { return productoId; }
    public BigDecimal getPrecioObjetivo() { return precioObjetivo; }
    public boolean isAlcanzado() { return alcanzado; }
    public Instant getActualizadoEn() { return actualizadoEn; }
}
