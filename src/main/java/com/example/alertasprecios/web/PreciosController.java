package com.example.alertasprecios.web;

import com.example.alertasprecios.domain.CambioPrecio;
import com.example.alertasprecios.kafka.PrecioProducer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/precios")
@Tag(name = "Precios", description = "Entrada de cambios de precio")
public class PreciosController {

    private final PrecioProducer producer;

    public PreciosController(PrecioProducer producer) {
        this.producer = producer;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED) // 202: lo hemos aceptado, se procesa de forma asíncrona
    @Operation(
            summary = "Registra un cambio de precio",
            description = "Publica el cambio en Kafka. El procesamiento es asíncrono: "
                    + "si la variación supera el umbral, se genera una alerta.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
            mediaType = "application/json",
            examples = @ExampleObject(name = "Bajada de precio", value = """
                    {
                      "productoId": "p1",
                      "nombre": "Leche entera 1L",
                      "precioAnterior": 1.00,
                      "precioNuevo": 0.80
                    }
                    """)))
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Cambio aceptado y publicado en Kafka",
                    content = @Content),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (por ejemplo, un precio menor o igual que 0)",
                    content = @Content)
    })
    public void recibir(@RequestBody CambioPrecio cambio) {
        producer.publicar(cambio);
    }
}
