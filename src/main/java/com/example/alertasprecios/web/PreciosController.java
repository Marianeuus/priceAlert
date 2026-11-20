package com.example.alertasprecios.web;

import com.example.alertasprecios.domain.CambioPrecio;
import com.example.alertasprecios.kafka.PrecioProducer;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/precios")
public class PreciosController {

    private final PrecioProducer producer;

    public PreciosController(PrecioProducer producer) {
        this.producer = producer;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED) // 202: lo hemos aceptado, se procesa de forma asíncrona
    public void recibir(@RequestBody CambioPrecio cambio) {
        producer.publicar(cambio);
    }
}
