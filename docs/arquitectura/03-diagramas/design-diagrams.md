# Diagramas — solución Cobre (tarea 1)

Renderización: abrir cada bloque `mermaid` en [Mermaid Live](https://mermaid.live) o en VS Code con extensión Mermaid; la misma idea puede trasladarse a draw.io.

## 1. Contexto (quién con quién habla)

```mermaid
flowchart LR
  subgraph Internet
    U[Cliente / integrador]
  end
  subgraph Cobre["Servicio notificaciones (Spring Boot)"]
    API[REST /notification_events]
    OBS[Logger notifications.delivery]
  end
  WH[Webhook HTTPS del cliente]
  CFG[Config YAML: webhooks + suscripciones]
  JSON[(notification_events.json)]
  N{{URL HTTPS por cliente en YAML; en la presentación se acuerda la URL de prueba}}

  U -->|GET list / GET id / POST replay| API
  API -->|POST payload JSON| WH
  JSON -->|ApplicationRunner al arranque| API
  CFG --> API
  CFG -.-> N
  API -.->|entregas, replays, fallos| OBS
```

## 2. Contenedor lógico (dentro del JAR)

```mermaid
flowchart TB
  subgraph app["Aplicación Spring Boot"]
    REST[NotificationEventController]
    UC[List / Get / Replay / Deliver use cases]
    REPO[InMemoryNotificationEventRepository]
    WHA[HttpWebhookDeliveryAdapter + RestClient]
    LOG[DeliveryAttemptLoggerAdapter]
    LOAD[JsonNotificationEventLoader]
  end

  REST --> UC
  UC --> REPO
  UC --> WHA
  WHA --> LOG
  LOAD --> REPO
```

## 3. Secuencia — listado con filtros

```mermaid
sequenceDiagram
  participant C as Cliente
  participant Ctrl as NotificationEventController
  participant UC as ListNotificationEventsUseCase
  participant R as NotificationEventRepository

  C->>Ctrl: GET /notification_events?client_id=&from=&to=&delivery_status=
  Ctrl->>UC: execute(...)
  UC->>R: findAllByClientId
  R-->>UC: eventos
  Note over UC: filtra por createdAt + status, pagina
  UC-->>Ctrl: ListResult
  Ctrl-->>C: 200 JSON
```

## 4. Secuencia — replay (fallo → reintento)

```mermaid
sequenceDiagram
  participant C as Cliente
  participant Ctrl as NotificationEventController
  participant RU as ReplayNotificationEventUseCase
  participant R as NotificationEventRepository
  participant Sub as SubscriptionValidationPort
  participant WH as WebhookDeliveryPort
  participant Log as DeliveryAttemptLoggerPort

  C->>Ctrl: POST .../replay?client_id=
  Ctrl->>RU: execute(id, clientId)
  RU->>R: findById
  alt no existe o no es suyo
    RU-->>C: 404
  else estado no FAILED
    RU-->>C: 409
  else OK
    RU->>Sub: ensureSubscribed
    RU->>WH: deliver(event)
    Note over WH: HTTPS, retries, logs por intento
    WH-->>RU: COMPLETED / FAILED
    RU->>R: save estado
    RU->>Log: logReplay
    RU-->>Ctrl: evento actualizado
    Ctrl-->>C: 200 JSON
  end
```

## 5. Evolución producción (nota en slide, no está en el código)

```mermaid
flowchart LR
  A[Hoy: monolito + memoria + logs] --> B[Cola outbox / SQS]
  B --> C[Workers entrega + DLQ]
  C --> D[DB + idempotencia + métricas]
```

En la defensa oral, usar el bloque 5 como **una sola frase**, por ejemplo: «este repositorio cubre el case; en producción conviene separar la entrega de la API mediante cola y persistencia».
