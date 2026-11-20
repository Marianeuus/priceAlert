package com.example.alertasprecios.persistence;

import com.example.alertasprecios.domain.Alerta;
import com.example.alertasprecios.domain.BajadaImportante;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "alertas")
public class AlertaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String tipo;
    private String productoId;
    private String descripcion;
    private double variacionPorcentaje;
    private Instant fecha;

    protected AlertaEntity() {
        // requerido por JPA
    }

    public static AlertaEntity desde(Alerta alerta) {
        var e = new AlertaEntity();
        e.tipo = (alerta instanceof BajadaImportante) ? "BAJADA" : "SUBIDA";
        e.productoId = alerta.cambio().productoId();
        e.descripcion = alerta.descripcion();
        e.variacionPorcentaje = alerta.cambio().variacionPorcentaje();
        e.fecha = alerta.cambio().fecha();
        return e;
    }

    public Long getId() { return id; }
    public String getTipo() { return tipo; }
    public String getProductoId() { return productoId; }
    public String getDescripcion() { return descripcion; }
    public double getVariacionPorcentaje() { return variacionPorcentaje; }
    public Instant getFecha() { return fecha; }
}
