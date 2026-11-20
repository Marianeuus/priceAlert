package com.example.alertasprecios.persistence;

import com.example.alertasprecios.domain.CambioPrecio;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cambios_precio")
public class CambioPrecioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String productoId;
    private String nombre;
    private BigDecimal precioAnterior;
    private BigDecimal precioNuevo;
    private Instant fecha;

    protected CambioPrecioEntity() {
        // requerido por JPA
    }

    public static CambioPrecioEntity desde(CambioPrecio c) {
        var e = new CambioPrecioEntity();
        e.productoId = c.productoId();
        e.nombre = c.nombre();
        e.precioAnterior = c.precioAnterior();
        e.precioNuevo = c.precioNuevo();
        e.fecha = c.fecha();
        return e;
    }

    public Long getId() { return id; }
    public String getProductoId() { return productoId; }
    public String getNombre() { return nombre; }
    public BigDecimal getPrecioAnterior() { return precioAnterior; }
    public BigDecimal getPrecioNuevo() { return precioNuevo; }
    public Instant getFecha() { return fecha; }
}
