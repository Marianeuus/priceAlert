package com.example.alertasprecios.web;

import com.example.alertasprecios.service.ObjetivoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/objetivos")
@Tag(name = "Objetivos", description = "Precio objetivo por producto")
public class ObjetivosController {

    private final ObjetivoService service;

    public ObjetivosController(ObjetivoService service) {
        this.service = service;
    }

    // PUT porque es idempotente: repetir la misma petición deja el mismo resultado
    @PutMapping("/{productoId}")
    @Operation(summary = "Define el precio objetivo de un producto",
            description = "Se genera una alerta OBJETIVO_ALCANZADO la primera vez que el precio llega "
                    + "a ese valor o baja de él. Si el objetivo ya existía, se actualiza y la alerta se reactiva.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Objetivo guardado"),
            @ApiResponse(responseCode = "400", description = "Precio objetivo inválido (debe ser mayor que 0)",
                    content = @Content)
    })
    public ObjetivoDto definir(@PathVariable String productoId,
                               @Valid @RequestBody ObjetivoRequest peticion) {
        return ObjetivoDto.desde(service.guardar(productoId, peticion.precioObjetivo()));
    }

    @GetMapping
    @Operation(summary = "Lista los precios objetivo definidos")
    public List<ObjetivoDto> listar() {
        return service.listar().stream()
                .map(ObjetivoDto::desde)
                .toList();
    }
}
