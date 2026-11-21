package com.example.alertasprecios.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Huella de un mensaje de Kafka que ya hemos procesado. */
@Entity
@Table(name = "mensajes_procesados")
public class MensajeProcesadoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String topic;
    private int particion;
    private long offsetKafka;
    private Instant procesadoEn;

    protected MensajeProcesadoEntity() {
        // requerido por JPA
    }

    public static MensajeProcesadoEntity de(String topic, int particion, long offsetKafka) {
        var e = new MensajeProcesadoEntity();
        e.topic = topic;
        e.particion = particion;
        e.offsetKafka = offsetKafka;
        e.procesadoEn = Instant.now();
        return e;
    }

    public Long getId() { return id; }
    public String getTopic() { return topic; }
    public int getParticion() { return particion; }
    public long getOffsetKafka() { return offsetKafka; }
    public Instant getProcesadoEn() { return procesadoEn; }
}
