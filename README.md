# Notificaciones Cobre — Spring Boot

API para consultar eventos de notificación y reintentar entregas fallidas hacia webhooks HTTPS, con arquitectura hexagonal bajo el paquete `com.testprogramacion.notifications`.

**Documentación:** guía, **lista breve** del case y entregables, **diagramas** (Mermaid) y enlaces en [`docs/README.md`](docs/README.md).

## Stack

- Java 21 (toolchain)
- Spring Boot 4.0.6
- Spring Web (RestClient)
- Spring Validation
- Gradle 8.14

## Cómo correr

```bash
./gradlew bootRun
```

La app escucha en `http://localhost:8080`.

Tests:

```bash
./gradlew test
```

JAR ejecutable:

```bash
./gradlew bootJar
java -jar build/libs/testprogramacion-0.0.1.jar
```

## Carga de `notification_events.json`

Al iniciar, un `ApplicationRunner` de alta prioridad lee el recurso configurado (por defecto `classpath:notification_events.json`) y persiste los eventos en un repositorio en memoria. La ruta se define en `application.yml`:

```yaml
notifications:
  events:
    resource: classpath:notification_events.json
```

## Webhooks y reintentos

Los destinos por cliente viven en configuración (no se aceptan URLs arbitrarias en runtime). Solo se permiten URLs **HTTPS** que coincidan exactamente con una entrada configurada (mitigación básica SSRF).

```yaml
notifications:
  webhooks:
    clients:
      CLIENT001: "https://httpbin.org/post"
```

Reintentos: un intento inicial más hasta `max-retries` reintentos, con backoff exponencial a partir de `initial-backoff` (por defecto 1s, 2s, 4s).

```yaml
notifications:
  retry:
    max-retries: 3
    initial-backoff: 1s
```

Entrega opcional al arranque (desactivada por defecto para no alterar los estados semilla antes de probar replay):

```yaml
notifications:
  delivery:
    run-on-startup: false
```

## Estructura (hexagonal)

- `com.testprogramacion.notifications.domain` — modelo, puertos salientes, excepciones de dominio
- `com.testprogramacion.notifications.application.usecase` — casos de uso
- `com.testprogramacion.notifications.infrastructure` — REST, persistencia en memoria, cliente webhook, loader JSON, configuración, logs

La clase de arranque es `com.testprogramacion.Application`. Contrato de endpoints: [docs/api.md](docs/api.md).

## Endpoints

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/notification_events` | Lista paginada por `client_id` y filtros opcionales |
| GET | `/notification_events/{notification_event_id}` | Detalle por id y `client_id` |
| POST | `/notification_events/{notification_event_id}/replay` | Reintenta entrega solo si el estado es `FAILED` |

`client_id` es obligatorio en todos los casos (query param). Si un evento no existe o no pertenece al cliente, la API responde **404** (sin filtrar existencia entre clientes).

## Ejemplos curl

1. Listar eventos de `CLIENT001`:

```bash
curl -s "http://localhost:8080/notification_events?client_id=CLIENT001"
```

2. Filtrar por `delivery_status=completed`:

```bash
curl -s "http://localhost:8080/notification_events?client_id=CLIENT001&delivery_status=completed"
```

3. Rango por **fecha de creación** del evento (`createdAt`; si el JSON no trae `created_at`, coincide con `delivery_date` al cargar):

```bash
curl -s "http://localhost:8080/notification_events?client_id=CLIENT001&from=2024-03-15T09:00:00Z&to=2024-03-15T12:00:00Z"
```

4. Obtener `EVT001` con el cliente correcto:

```bash
curl -s "http://localhost:8080/notification_events/EVT001?client_id=CLIENT001"
```

5. `EVT003` con otro cliente (no filtra existencia → 404):

```bash
curl -i "http://localhost:8080/notification_events/EVT003?client_id=CLIENT001"
```

6. Replay válido (`EVT003` es `FAILED` y pertenece a `CLIENT002`):

```bash
curl -s -X POST "http://localhost:8080/notification_events/EVT003/replay?client_id=CLIENT002"
```

7. Replay de evento no fallido (409):

```bash
curl -i -X POST "http://localhost:8080/notification_events/EVT001/replay?client_id=CLIENT001"
```

8. Replay `EVT005` con `CLIENT003`:

```bash
curl -s -X POST "http://localhost:8080/notification_events/EVT005/replay?client_id=CLIENT003"
```

9. Replay `EVT009` con `CLIENT003`:

```bash
curl -s -X POST "http://localhost:8080/notification_events/EVT009/replay?client_id=CLIENT003"
```

10. Observabilidad: revisar logs del logger `notifications.delivery` (intento, fallo, éxito, agotamiento, replay):

```bash
./gradlew bootRun 2>&1 | grep notifications
```

## Documentación

En [`docs/README.md`](docs/README.md) están la guía, una **lista breve** del case y los entregables, y el orden de lectura. **Diagramas** (contexto, contenedor, secuencias, evolución): [`docs/arquitectura/03-diagramas/design-diagrams.md`](docs/arquitectura/03-diagramas/design-diagrams.md).
