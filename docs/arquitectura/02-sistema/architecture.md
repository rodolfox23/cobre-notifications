# Arquitectura

Criterio de filtros de fecha en el listado: ver **ADR-09** en [`architecture-decisions.md`](architecture-decisions.md) (alineación explícita con el case y con el código; corrección respecto a redacciones antiguas del PDF que citaban solo `delivery_date`). Rango inválido `from` > `to`: ver **ADR-10**.

## Hexagonal

El módulo `notifications` separa:

- **Dominio**: entidades (`NotificationEvent`), enums (`DeliveryStatus`), reglas simples (`belongsTo`), puertos salientes (repositorio, webhook, suscripción, logging de intentos) y excepciones de dominio.
- **Aplicación**: casos de uso que coordinan puertos (`List`, `Get`, `Deliver`, `Replay`) sin conocer HTTP, JSON de archivo ni Spring.
- **Infraestructura**: controladores REST, DTOs, repositorio en memoria, `JsonNotificationEventLoader`, `HttpWebhookDeliveryAdapter` (RestClient + backoff manual), configuración `@ConfigurationProperties`, `DeliveryAttemptLoggerAdapter` (SLF4J).

Los adaptadores de entrada son los controladores Spring que invocan casos de uso directamente (sin interfaces de puerto de entrada adicionales), con un alcance **reducido a propósito**.

El listado filtra `from`/`to` por **creación** (`createdAt`). En el JSON puede incluirse opcionalmente `created_at`; si no viene, el loader reutiliza el instante de `delivery_date` sin duplicar datos.

## Flujo de entrega webhook

1. El caso de uso `DeliverNotificationUseCase` carga el evento, valida suscripción y delega en `WebhookDeliveryPort`.
2. El adaptador HTTP resuelve la URL **solo** desde configuración, valida esquema HTTPS y allowlist contra el mapa de clientes.
3. Se envía `POST` JSON (`event_id`, `event_type`, `content`, `delivery_date`, `client_id`).
4. Cada intento registra un log estructurado; ante `2xx` se marca `COMPLETED` y persiste; si se agotan los intentos, `FAILED` y persiste.

## Flujo de replay

1. `ReplayNotificationEventUseCase` valida existencia, pertenencia de `client_id` y que el estado sea `FAILED` (si no, `409`).
2. Valida suscripción y reutiliza el mismo pipeline de entrega con reintentos.
3. Persiste el estado final y emite log de replay con estado previo y final.

## Ownership por `client_id`

- Listados siempre filtran por `client_id` obligatorio.
- Detalle y replay devuelven **404** si el id no existe o el evento pertenece a otro cliente.

## Reintentos y resiliencia

Backoff exponencial manual entre intentos (1s → 2s → 4s por defecto). Los errores de red o HTTP no `2xx` cuentan como fallo de intento. Los fallos de webhook no detienen el arranque de la aplicación.

## Observabilidad básica

Logger dedicado `notifications.delivery` con mensajes clave: intento, fallo de intento, éxito, agotamiento y replay. No se registra el cuerpo completo del contenido del evento ni secretos.

## Cómo monitorear desviaciones (equipo interno)

En este alcance, correlacionar `event_id`, `client_id`, número de intento y resultado permite auditar reclamos. En producción se evolucionaría hacia:

- Métricas Micrometer/Prometheus (tasas de éxito/fallo por cliente, latencia p95/p99).
- Dashboards y alertas por ventanas deslizantes (spike de `FAILED` o caída de `2xx`).
- Tracing distribuido (OpenTelemetry) con `correlation_id` propagado desde la API hasta el cliente HTTP.
- Event store o cola **DLQ** (dead letter queue) para replays auditables y reproceso masivo.

Diagramas listos para presentación (Mermaid): ver [`design-diagrams.md`](../03-diagramas/design-diagrams.md).
