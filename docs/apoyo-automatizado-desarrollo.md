# Apoyo automatizado en el desarrollo

Durante el trabajo se utilizaron **asistentes basados en modelos de lenguaje** (consultas por navegador) y el **completado sugerido del editor de código** como ayuda de productividad. No se delegó la implementación completa del proyecto: el resultado se revisó, se probó con tests y se ajustó manualmente antes de integrarlo al repositorio.

## Tipos de apoyo

- **Consultas por navegador:** decisiones de diseño (por ejemplo códigos HTTP ante tenants), orden de validaciones en flujos sensibles, y redacción o revisión de documentación.
- **Editor de código:** sugerencias sobre imports, fragmentos repetitivos de tests (por ejemplo `jsonPath`) y firmas, sobre todo después de refactors ya definidos en el diseño.

## Ejemplos de consultas formuladas

- «Si un cliente pide `GET /notification_events/EVT003` con `client_id` de otro, ¿devuelvo 403 o 404? Quiero evitar filtrar existencia entre tenants.»
- «En replay, orden de validaciones: ¿primero suscripción o primero ownership? ¿Tiene sentido llamar al webhook si ya falló por no estar suscrito?»
- «Tengo RestClient con retries y `Thread.sleep` en el adaptador: ¿ante el panel técnico suena mal o es defendible en un case de alcance reducido?»
- «Dame casos borde para pruebas web: replay con COMPLETED, list con `delivery_status` inválido, y falta de `client_id`.»
- «En el POST al webhook mando `event_id` como identificador. Si el cliente recibe dos veces el mismo payload por un reintento, ¿qué debería garantizar el contrato (cabecera, cuerpo, documentación) sin meter lógica de idempotencia en nuestro dominio? ¿Qué les recomendaría en una línea en la doc de integración?»
- «Las URLs de webhook solo salen de `application.yml` y validamos HTTPS + coincidencia exacta con un mapa por `client_id`. ¿Qué agregarías como siguiente paso realista para endurecer SSRF, ordenado por coste/beneficio para un equipo pequeño?»
- «Para el listado paginado en memoria: si `from` > `to` en el tiempo, ¿400, 200 con vacío, o normalizar silenciosamente? Quiero una respuesta HTTP coherente y fácil de explicar al panel.»

## Evidencia visual (capturas)

Consultas por navegador alineadas con los bullets; cada bloque corresponde a un tema distinto.

### 1. Acceso entre clientes (404 vs 403)

Decisión **404** frente a **403** para no filtrar existencia entre clientes. Coherente con el repositorio (**mismo 404** en ambos casos; ver ADR-05).

![Evidencia 404 vs 403 tenants](evidencia/evidencia-01-404-vs-403-tenants.png)

### 2. Orden de validaciones en replay

Orden sugerido: autenticación / `client_id`, **ownership**, estado y reglas de replay, **suscripción**, luego webhook. En código, `ReplayNotificationEventUseCase` valida existencia y `belongsTo` antes de `ensureSubscribed` y de `deliver`.

![Evidencia orden replay](evidencia/evidencia-02-replay-orden-validaciones.png)

### 3. RestClient, reintentos y `Thread.sleep` (defensa en presentación)

Apoyo para argumentar el adaptador de infraestructura en un **case con poco alcance** y qué cambiaría en producción (resiliencia configurable, métricas, circuit breaker).

![Evidencia RestClient y backoff](evidencia/evidencia-03-restclient-threadsleep-panel.png)

### 4. Casos borde para pruebas web

Ideas para pruebas: replay con evento **COMPLETED**, listado con `delivery_status` inválido, falta de `client_id`; parte de ellas quedaron reflejadas en `NotificationEventsApiIT`.

![Evidencia casos borde tests](evidencia/evidencia-04-casos-borde-pruebas-web.png)

### 5. Idempotencia del webhook (contrato, no dominio)

Orientación sobre cabeceras (`X-Event-Id`, intento de entrega) y documentación para consumidores ante reintentos; el payload actual del proyecto sigue llevando `event_id` en JSON; las cabeceras extra serían evolución del contrato.

![Evidencia idempotencia webhook](evidencia/evidencia-05-idempotencia-webhook-contrato.png)

### 6. SSRF tras allowlist + HTTPS

Priorización de endurecimientos (por ejemplo bloqueo de rangos privados antes de la llamada) alineada con la mitigación descrita en [`arquitectura/02-sistema/security.md`](arquitectura/02-sistema/security.md).

![Evidencia SSRF endurecimiento](evidencia/evidencia-06-ssrf-endurecimiento.png)

### 7. Rango `from` > `to` en el listado

La conversación recomendaba **400 Bad Request** como invariante de contrato. Eso quedó aplicado en `NotificationEventController`: si ambos instantes vienen informados y `from` es posterior a `to`, la API responde **400**.

![Evidencia from mayor to HTTP](evidencia/evidencia-07-rango-from-to-http.png)

## Alcance

Las decisiones de negocio, la estructura hexagonal, los contratos de API y el comportamiento final quedaron definidos y verificados en la implementación; el apoyo automatizado limitó fricción en tareas repetitivas y en exploración de alternativas.
