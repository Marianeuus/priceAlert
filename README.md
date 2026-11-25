# Alertas de precios

Servicio pequeño basado en eventos para practicar **Java 17, Spring Boot 3 y Apache Kafka**.
Recibe cambios de precio de productos, los publica en Kafka, los procesa de forma asíncrona
y genera una alerta cuando el precio varía más de un umbral configurable.

## Flujo

```mermaid
flowchart LR
    Cliente([Cliente]) -->|POST /precios| API[PreciosController]
    API --> Prod[PrecioProducer]
    Prod -->|JSON · clave = productoId| Kafka[(Kafka · precios)]
    Kafka --> Cons[PrecioConsumer]
    Cons -->|si falla tras 3 reintentos| DLT[(Kafka · precios.DLT)]
    Cons --> Proc[ProcesadorPrecios]
    Proc --> Det[DetectorAlertas]
    Proc --> BD[(PostgreSQL)]
    Cliente2([Cliente]) -->|GET /alertas| AC[AlertasController]
    AC --> BD
```

1. `POST /precios` valida el cambio de precio y lo publica en el topic `precios` (responde `202 Accepted`).
2. `PrecioConsumer` lo lee y `ProcesadorPrecios` guarda el cambio, evalúa la alerta y registra la huella del mensaje en **una sola transacción**.
3. Si la variación supera el umbral (por defecto un 10 %), se guarda una alerta de `BAJADA` o `SUBIDA`.
4. Si un mensaje falla, se reintenta 3 veces y después se envía al **dead letter topic** `precios.DLT`.
5. `GET /alertas` devuelve las alertas generadas, de la más reciente a la más antigua.

## Tecnologías
- Java 17, Spring Boot 3.3 (Web, Validation, Data JPA)
- Apache Kafka (Spring Kafka), en local con Docker Compose en modo KRaft (sin ZooKeeper)
- PostgreSQL 16 con migraciones de **Flyway**
- Documentación OpenAPI con **springdoc** (Swagger UI)
- Docker (Dockerfile multi-etapa) y Docker Compose
- JUnit 5, AssertJ, Awaitility y `@EmbeddedKafka`

## Novedades de Java 17 usadas
- **Records** para el evento (`CambioPrecio`, con validaciones en el constructor compacto), las alertas y el DTO de la API
- **Sealed interface** (`Alerta`), que limita los tipos de alerta posibles a `BajadaImportante` y `SubidaImportante`
- **Pattern matching con `instanceof`**
- **Text blocks** en los tests y en la documentación de la API
- `Stream.toList()` y `String.formatted()`

## Cómo arrancarlo

Requisitos: JDK 17+, Maven y Docker.

### Opción A: infraestructura en Docker y la app desde Maven (desarrollo)

```bash
docker compose up -d        # Kafka (localhost:9092) y PostgreSQL (localhost:5433)
mvn spring-boot:run         # la app escucha en el puerto 8083
```

### Opción B: todo en Docker

```bash
docker compose --profile app up --build -d
docker compose logs -f app
```

En ambos casos:
- API: `http://localhost:8083`
- **Swagger UI**: `http://localhost:8083/swagger-ui.html`
- Documentación OpenAPI (JSON): `http://localhost:8083/v3/api-docs`

Para pararlo todo: `docker compose --profile app down` (añade `-v` para borrar también los datos de PostgreSQL).

### Probar la API

Desde Swagger UI (botón *Try it out*) o con curl:

```bash
# Bajada de un 20 %: genera una alerta
curl -X POST http://localhost:8083/precios \
  -H "Content-Type: application/json" \
  -d '{"productoId":"p1","nombre":"Leche entera 1L","precioAnterior":1.00,"precioNuevo":0.80}'

# Consultar las alertas
curl http://localhost:8083/alertas
```

Respuesta de `POST /precios`:

![Respuesta de POST /precios](docs/post-precios.png)

Respuesta de `GET /alertas`:

![Respuesta de GET /alertas](docs/get-alertas.png)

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

### Precio objetivo

```bash
# Avisar cuando la leche llegue a 0,90 € o menos
curl -X PUT http://localhost:8083/objetivos/p1 \
  -H "Content-Type: application/json" \
  -d '{"precioObjetivo": 0.90}'
```

La primera vez que un cambio de precio llega a ese valor o baja de él, se genera una alerta
`OBJETIVO_ALCANZADO`. Si se vuelve a definir el objetivo, la alerta se reactiva.

## Configuración

| Propiedad | Descripción | Valor por defecto |
|---|---|---|
| `server.port` | Puerto de la API | `8083` |
| `app.kafka.topic-precios` | Nombre del topic | `precios` |
| `app.alertas.umbral-porcentaje` | % de variación que genera alerta | `10` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a PostgreSQL (variables de entorno) | `localhost:5433/alertas` (solo desarrollo) |

## Tests

```bash
mvn test
```

- **Unitarios** (`DetectorAlertasTest`): la lógica de negocio, sin Spring.
- **Integración** (`FlujoPreciosIntegrationTest`): el flujo REST → Kafka → consumidor → base de datos sobre un
  **Kafka embebido** y H2 en modo PostgreSQL, con las mismas migraciones de Flyway (no necesita Docker).
  Cubre también los mensajes duplicados, los mensajes malformados que van al dead letter topic y la
  disponibilidad de la documentación OpenAPI. Como el consumidor es asíncrono, se usa Awaitility en lugar de `Thread.sleep`.

## Decisiones de diseño
- **Clave del mensaje = `productoId`**: todos los cambios de un mismo producto van a la misma partición y mantienen el orden.
- **`202 Accepted`** en el endpoint, porque el procesamiento es asíncrono.
- **Idempotencia en el consumidor**: Kafka entrega "al menos una vez", así que cada mensaje procesado deja su huella
  (topic + partición + offset) en la tabla `mensajes_procesados`, dentro de la misma transacción que el resto de cambios.
  Un mensaje repetido se ignora. Limitación: no protege contra un cliente que envíe dos veces el mismo `POST`.
- **Dead letter topic**: tras 3 reintentos, un mensaje que falla va a `precios.DLT` en lugar de bloquear el consumo.
  Los mensajes que no se pueden deserializar van directamente, sin reintentos.
- **Flyway gestiona el esquema** (`ddl-auto: none`): los cambios de base de datos son migraciones versionadas.
- **DTO en la API**: no se expone la entidad JPA directamente.
- **Lógica de negocio sin Spring** (`DetectorAlertas`), para poder testearla de forma aislada.
- **Dockerfile multi-etapa** y usuario sin privilegios en la imagen final.

## Posibles mejoras
- Gestión de productos y alertas por producto con precio objetivo
- Identificador de evento en el mensaje para deduplicar también los `POST` repetidos
- Testcontainers con un PostgreSQL real en los tests
- Dividirlo en dos servicios (productor y consumidor)
