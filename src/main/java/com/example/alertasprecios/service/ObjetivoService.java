package com.example.alertasprecios.service;

import com.example.alertasprecios.persistence.ObjetivoPrecioEntity;
import com.example.alertasprecios.persistence.ObjetivoPrecioRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ObjetivoService {

    private final ObjetivoPrecioRepository repository;

    public ObjetivoService(ObjetivoPrecioRepository repository) {
        this.repository = repository;
    }

    /** Crea el objetivo del producto o, si ya existe, lo actualiza (y reactiva la alerta). */
    @Transactional
    public ObjetivoPrecioEntity guardar(String productoId, BigDecimal precioObjetivo) {
        var objetivo = repository.findByProductoId(productoId)
                .map(existente -> {
                    existente.actualizarObjetivo(precioObjetivo);
                    return existente;
                })
                .orElseGet(() -> ObjetivoPrecioEntity.nuevo(productoId, precioObjetivo));
        return repository.save(objetivo);
    }

    @Transactional(readOnly = true)
    public List<ObjetivoPrecioEntity> listar() {
        return repository.findAll();
    }
}
