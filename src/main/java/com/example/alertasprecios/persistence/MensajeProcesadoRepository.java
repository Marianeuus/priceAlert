package com.example.alertasprecios.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MensajeProcesadoRepository extends JpaRepository<MensajeProcesadoEntity, Long> {

    boolean existsByTopicAndParticionAndOffsetKafka(String topic, int particion, long offsetKafka);
}
