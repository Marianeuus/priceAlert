package com.example.alertasprecios.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertaRepository extends JpaRepository<AlertaEntity, Long> {

    List<AlertaEntity> findAllByOrderByFechaDesc();
}
