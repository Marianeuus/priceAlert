package com.example.alertasprecios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.alertasprecios.persistence.AlertaEntity;
import com.example.alertasprecios.persistence.AlertaRepository;
import com.example.alertasprecios.persistence.CambioPrecioRepository;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;

/**
 * Test de integración del flujo completo: REST -> Kafka -> consumidor -> BD.
 * Usa un Kafka embebido: no necesita Docker ni un Kafka externo.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@EmbeddedKafka(partitions = 3, topics = "precios")
class FlujoPreciosIntegrationTest {

    @Autowired
    TestRestTemplate rest;

    @Autowired
    AlertaRepository alertas;

    @Autowired
    CambioPrecioRepository cambios;

    private HttpEntity<String> json(String productoId, String anterior, String nuevo) {
        // Text block (Java 15+)
        String body = """
                {
                  "productoId": "%s",
                  "nombre": "Producto de prueba",
                  "precioAnterior": %s,
                  "precioNuevo": %s
                }
                """.formatted(productoId, anterior, nuevo);

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private List<AlertaEntity> alertasDe(String productoId) {
        return alertas.findAll().stream()
                .filter(a -> a.getProductoId().equals(productoId))
                .toList();
    }

    @Test
    void bajadaGrandeGeneraAlertaDeBajada() {
        String id = "bajada-" + UUID.randomUUID();

        var respuesta = rest.postForEntity("/precios", json(id, "1.00", "0.80"), Void.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        // El procesamiento es asíncrono: esperamos a que el consumidor termine
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(alertasDe(id))
                        .singleElement()
                        .satisfies(a -> assertThat(a.getTipo()).isEqualTo("BAJADA")));
    }

    @Test
    void subidaGrandeGeneraAlertaDeSubida() {
        String id = "subida-" + UUID.randomUUID();

        rest.postForEntity("/precios", json(id, "1.00", "1.30"), Void.class);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(alertasDe(id))
                        .singleElement()
                        .satisfies(a -> assertThat(a.getTipo()).isEqualTo("SUBIDA")));
    }

    @Test
    void variacionPequenaSeGuardaPeroNoGeneraAlerta() {
        String id = "pequena-" + UUID.randomUUID();

        rest.postForEntity("/precios", json(id, "1.00", "1.05"), Void.class);

        // Primero esperamos a que el cambio se haya procesado y guardado...
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(cambios.findAll())
                        .anyMatch(c -> c.getProductoId().equals(id)));
        // ...y entonces comprobamos que no hay alerta
        assertThat(alertasDe(id)).isEmpty();
    }

    @Test
    void precioInvalidoDevuelve400() {
        var respuesta = rest.postForEntity("/precios", json("p-malo", "1.00", "0"), String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
