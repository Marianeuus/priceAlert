# Alertas de precios

Servicio pequeño basado en eventos para practicar **Java 17, Spring Boot 3 y Apache Kafka**.
Recibe cambios de precio de productos, los publica en Kafka, los procesa de forma asíncrona
y genera una alerta cuando el precio varía más de un umbral configurable.

## Flujo

```mermaid
flowchart LR
    Cliente([Cliente]) -->|POST /precios| API[PreciosController]
    API --> Prod[PrecioProducer]
    Prod -->|JSON · clave = productoId| Kafka[(Kafka · topic precios)]
    Kafka --> Cons[PrecioConsumer]
    Cons --> Proc[ProcesadorPrecios]
    Proc --> Det[DetectorAlertas]
    Proc --> BD[(H2)]
    Cliente2([Cliente]) -->|GET /alertas| AC[AlertasController]
    AC --> BD
```

1. `POST /precios` valida el cambio de precio y lo publica en el topic `precios` (responde `202 Accepted`).
2. `PrecioConsumer` lo lee, y `ProcesadorPrecios` guarda el cambio y evalúa la alerta en **una sola transacción**.
3. Si la variación supera el umbral (por defecto un 10 %), se guarda una alerta de `BAJADA` o `SUBIDA`.
4. `GET /alertas` devuelve las alertas generadas, de la más reciente a la más antigua.

## Tecnologías
- Java 17, Spring Boot 3.3 (Web, Validation, Data JPA)
- Apache Kafka (Spring Kafka), en local con Docker Compose en modo KRaft (sin ZooKeeper)
- H2 en memoria
- JUnit 5, AssertJ, Awaitility y `@EmbeddedKafka`

## Novedades de Java 17 usadas
- **Records** para el evento (`CambioPrecio`, con validaciones en el constructor compacto), las alertas y el DTO de la API
- **Sealed interface** (`Alerta`), que limita los tipos de alerta posibles a `BajadaImportante` y `SubidaImportante`
- **Pattern matching con `instanceof`**
- **Text blocks** en los tests, para el JSON de ejemplo
- `Stream.toList()` y `String.formatted()`

## Cómo arrancarlo

Requisitos: JDK 17+, Maven y Docker.

```bash
docker compose up -d        # Kafka en localhost:9092
mvn spring-boot:run         # la app escucha en el puerto 8083 (server.port en application.yml)
```

### Probar la API

```bash
# Bajada de un 20 %: genera una alerta
curl -X POST http://localhost:8083/precios \
  -H "Content-Type: application/json" \
  -d '{"productoId":"p1","nombre":"Leche entera 1L","precioAnterior":1.00,"precioNuevo":0.80}'

# Consultar las alertas
curl http://localhost:8083/alertas
```

Respuesta de ejemplo de `GET /alertas`:

```json
[
  {
    "id": 1,
    "tipo": "BAJADA",
    "productoId": "p1",
    "descripcion": "BAJADA de -20,0% en Leche entera 1L",
    "variacionPorcentaje": -20.0,
    "fecha": "2026-11-16T15:49:17.061Z"
  }
]
```

Un precio menor o igual que 0 devuelve `400 Bad Request`.

## Configuración

| Propiedad | Descripción | Valor por defecto |
|---|---|---|
| `server.port` | Puerto de la API | `8083` |
| `app.kafka.topic-precios` | Nombre del topic | `precios` |
| `app.alertas.umbral-porcentaje` | % de variación que genera alerta | `10` |

## Tests

```bash
mvn test
```

- **Unitarios** (`DetectorAlertasTest`): la lógica de negocio, sin Spring.
- **Integración** (`FlujoPreciosIntegrationTest`): el flujo REST → Kafka → consumidor → base de datos sobre un
  **Kafka embebido** (no necesita Docker). Como el consumidor es asíncrono, se usa Awaitility en lugar de `Thread.sleep`.

## Decisiones de diseño
- **Clave del mensaje = `productoId`**: todos los cambios de un mismo producto van a la misma partición y mantienen el orden.
- **`202 Accepted`** en el endpoint, porque el procesamiento es asíncrono.
- **`ErrorHandlingDeserializer`**: un mensaje mal formado no bloquea el consumidor.
- **DTO en la API**: no se expone la entidad JPA directamente.
- **Lógica de negocio sin Spring** (`DetectorAlertas`), para poder testearla de forma aislada.

## Posibles mejoras
- Dead letter topic para los mensajes que fallan
- Idempotencia en el consumidor (evitar duplicados si Kafka reentrega un mensaje)
- Base de datos persistente (PostgreSQL) y migraciones con Flyway
- Dividirlo en dos servicios (productor y consumidor) y un `Dockerfile` para la app
