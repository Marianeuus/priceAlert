package com.example.alertasprecios.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObjetivoPrecioRepository extends JpaRepository<ObjetivoPrecioEntity, Long> {

    Optional<ObjetivoPrecioEntity> findByProductoId(String productoId);
}
