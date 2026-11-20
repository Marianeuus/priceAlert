package com.example.alertasprecios.web;

import com.example.alertasprecios.persistence.AlertaRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/alertas")
public class AlertasController {

    private final AlertaRepository repository;

    public AlertasController(AlertaRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<AlertaDto> listar() {
        return repository.findAllByOrderByFechaDesc().stream()
                .map(AlertaDto::desde)
                .toList(); // Stream.toList(): Java 16+
    }
}
