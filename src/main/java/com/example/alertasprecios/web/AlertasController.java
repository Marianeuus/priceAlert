package com.example.alertasprecios.web;

import com.example.alertasprecios.persistence.AlertaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/alertas")
@Tag(name = "Alertas", description = "Consulta de las alertas generadas")
public class AlertasController {

    private final AlertaRepository repository;

    public AlertasController(AlertaRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @Operation(summary = "Lista las alertas generadas",
            description = "De la más reciente a la más antigua.")
    public List<AlertaDto> listar() {
        return repository.findAllByOrderByFechaDesc().stream()
                .map(AlertaDto::desde)
                .toList(); // Stream.toList(): Java 16+
    }
}
