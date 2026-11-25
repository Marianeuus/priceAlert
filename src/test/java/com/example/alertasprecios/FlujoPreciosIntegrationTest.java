package com.example.alertasprecios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.alertasprecios.domain.CambioPrecio;
import com.example.alertasprecios.persistence.AlertaEntity;
import com.example.alertasprecios.persistence.AlertaRepository;
import com.example.alertasprecios.persistence.CambioPrecioRepository;
import com.example.alertasprecios.service.ProcesadorPrecios;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

/**
 * Test de integración del flujo completo: REST -> Kafka -> consumidor -> BD.
 * Usa un Kafka embebido y H2 en modo PostgreSQL: no necesita Docker.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
                // Los tests usan H2 en modo PostgreSQL, con las mismas migraciones de Flyway
                "spring.datasource.url=jdbc:h2:mem:alertas_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.datasource.driver-class-name=org.h2.Driver"
        })
@EmbeddedKafka(partitions = 3, topics = {"precios", "precios.DLT"})
class FlujoPreciosIntegrationTest {

    @Autowired
    TestRestTemplate rest;

    @Autowired
    AlertaRepository alertas;

    @Autowired
    CambioPrecioRepository cambios;

    @Autowired
    ProcesadorPrecios procesador;

    @Autowired
    EmbeddedKafkaBroker broker;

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

    @Test
    void mismoMensajeEntregadoDosVecesGeneraUnaSolaAlerta() {
        String id = "duplicado-" + UUID.randomUUID();
        var cambio = new CambioPrecio(id, "Producto duplicado",
                new BigDecimal("1.00"), new BigDecimal("0.70"), Instant.now());
        long offset = System.nanoTime();

        // Simulamos que Kafka reentrega el mismo mensaje (mismo topic, partición y offset)
        procesador.procesar(cambio, "topic-de-prueba", 0, offset);
        procesador.procesar(cambio, "topic-de-prueba", 0, offset);

        assertThat(alertasDe(id)).hasSize(1);
    }

    @Test
    void mensajeMalformadoSeDerivaAlDeadLetterTopic() {
        // Publicamos directamente en Kafka un mensaje que no es un JSON válido
        var producerFactory = new DefaultKafkaProducerFactory<>(
                KafkaTestUtils.producerProps(broker), new StringSerializer(), new StringSerializer());
        var template = new KafkaTemplate<>(producerFactory);
        template.send("precios", "clave-mala", "esto no es un json");
        template.flush();

        // ...y comprobamos que aparece en precios.DLT
        var props = KafkaTestUtils.consumerProps("test-dlt-" + UUID.randomUUID(), "true", broker);
        try (var consumer = new DefaultKafkaConsumerFactory<>(
                props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            consumer.subscribe(List.of("precios.DLT"));
            var registro = KafkaTestUtils.getSingleRecord(consumer, "precios.DLT", Duration.ofSeconds(30));
            assertThat(registro.value()).isEqualTo("esto no es un json");
        }
    }

    @Test
    void documentacionOpenApiDisponible() {
        var respuesta = rest.getForEntity("/v3/api-docs", String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).contains("/precios", "/alertas");
    }

    private HttpEntity<String> jsonPlano(String body) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private long cambiosGuardados(String productoId) {
        return cambios.findAll().stream()
                .filter(c -> c.getProductoId().equals(productoId))
                .count();
    }

    @Test
    void objetivoAlcanzadoGeneraAlertaUnaSolaVez() {
        String id = "objetivo-" + UUID.randomUUID();

        var guardado = rest.exchange("/objetivos/" + id, HttpMethod.PUT,
                jsonPlano("{\"precioObjetivo\": 0.90}"), String.class);
        assertThat(guardado.getStatusCode()).isEqualTo(HttpStatus.OK);

        // 1.00 -> 0.85: baja un 15 % (alerta de bajada) y además llega al objetivo
        rest.postForEntity("/precios", json(id, "1.00", "0.85"), Void.class);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(alertasDe(id))
                        .extracting(AlertaEntity::getTipo)
                        .containsExactlyInAnyOrder("BAJADA", "OBJETIVO_ALCANZADO"));

        // 0.85 -> 0.80: sigue por debajo del objetivo, pero ya estaba alcanzado y la bajada es pequeña
        rest.postForEntity("/precios", json(id, "0.85", "0.80"), Void.class);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(cambiosGuardados(id)).isEqualTo(2));

        assertThat(alertasDe(id)).hasSize(2);
    }

    @Test
    void objetivoInvalidoDevuelve400() {
        var respuesta = rest.exchange("/objetivos/p-malo", HttpMethod.PUT,
                jsonPlano("{\"precioObjetivo\": -1}"), String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void objetivoDefinidoApareceEnElListado() {
        String id = "listado-" + UUID.randomUUID();

        rest.exchange("/objetivos/" + id, HttpMethod.PUT,
                jsonPlano("{\"precioObjetivo\": 1.25}"), String.class);

        var listado = rest.getForEntity("/objetivos", String.class);
        assertThat(listado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listado.getBody()).contains(id);
    }
}
