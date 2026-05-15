# Documento de Arquitectura Técnica

## Notification Delivery System

**Sistema de entrega de notificaciones y API self-service**

| Campo | Valor |
|--------|--------|
| **Revisión del documento** | 1.2 |
| **Fecha** | Mayo 2026 |
| **Lenguaje** | Java 21 (toolchain Gradle) |
| **Framework** | Spring Boot 4.0.6 (Spring Framework 7) |
| **Build** | Gradle 8.14+ |
| **Arquitectura** | Hexagonal (Ports & Adapters) |
| **Clasificación** | Confidencial — presentación ante panel técnico |

Redacción y criterio técnico de este documento: **material entregado para el case** (alineado al código del repositorio). No confundir con los PDF de referencia en [`entrega/`](../entrega/) ni con el enunciado oficial de Cobre.

Este documento formaliza el diseño e implementación del repositorio de referencia. Las decisiones detalladas por ítem están en [`architecture-decisions.md`](../02-sistema/architecture-decisions.md).

---

## Tabla de contenidos

1. [Objetivos y alcance](#1-objetivos-y-alcance)
2. [Vista de contexto](#2-vista-de-contexto)
3. [Vista de contenedores y componentes](#3-vista-de-contenedores-y-componentes)
4. [Flujos clave](#4-flujos-clave)
5. [Escalabilidad](#5-escalabilidad)
6. [Resiliencia](#6-resiliencia)
7. [Observabilidad](#7-observabilidad)
8. [Seguridad (OWASP Top 10)](#8-seguridad-owasp-top-10)
9. [Riesgos y trade-offs](#9-riesgos-y-trade-offs)
10. [Cierre](#10-cierre)

---

## 1. Objetivos y alcance

### 1.1 Objetivo

Se describe el diseño de una solución para la entrega de notificaciones transaccionales hacia clientes externos mediante **webhooks HTTPS**, junto con una **API REST self-service** que permite consultar eventos y reenviar notificaciones fallidas (**replay**).

La implementación de referencia se basa en:

- **Java 21** y **Spring Boot 4.0.6** como plataforma de ejecución (JAR ejecutable vía `./gradlew bootRun` o `java -jar`).
- **Arquitectura hexagonal** con capas `domain`, `application` e `infrastructure` bajo `com.testprogramacion.notifications`.
- **Fuente inicial de datos:** `notification_events.json` en el classpath, cargada al arranque mediante `JsonNotificationEventLoader`.
- **Repositorio in-memory** thread-safe (`ConcurrentHashMap`).
- **Configuración YAML** para webhooks por cliente, parámetros de reintento y suscripciones.
- **Cliente HTTP** basado en `RestClient` con backoff exponencial **manual** entre intentos.
- **Logs operativos** centralizados en el logger `notifications.delivery`.
- **Mismo criterio de 404** para evento inexistente o que no pertenece al `client_id` solicitante (ver ADR-05).

### 1.2 Alcance

- Carga inicial de eventos desde `notification_events.json`.
- Consulta de eventos por `client_id` con filtros opcionales por **`delivery_status`** y por **rango de fechas sobre la fecha de creación del evento** (`createdAt`; en el JSON el campo opcional es `created_at`). Los query params son `from` y `to` (ISO-8601). Si el JSON no incluye `created_at`, el loader asigna a `createdAt` el mismo instante que `delivery_date` para no duplicar datos en el archivo semilla.
- Paginación mediante `page` y `size` (base 0; tamaño máximo limitado en el controlador).
- Consulta de detalle por `notification_event_id`.
- **Replay** solo si el estado de entrega es **FAILED**.
- Validación de **ownership** por `client_id` en todos los endpoints.
- Validación de **suscripción activa** antes de cada entrega y replay.
- Envío **HTTPS POST** al webhook configurado para el cliente.
- Reintentos con backoff exponencial (por defecto 1 s, 2 s, 4 s tras el intento inicial, según configuración).
- Actualización del **estado final** de entrega en el repositorio.

Contrato HTTP detallado: [`api.md`](../../api.md).

### 1.3 Fuera del alcance

- Persistencia en base de datos relacional o documental.
- Autenticación y autorización reales (OAuth 2.0, JWT, API keys).
- Colas de mensajes productivas (SQS, Kafka, RabbitMQ).
- Dead letter queue real y patrón Outbox transaccional.
- Métricas Micrometer/Prometheus y tracing distribuido productivos.
- Rate limiting productivo.

---

## 2. Vista de contexto

### 2.1 Actores principales

| Actor | Responsabilidad |
|--------|-----------------|
| Cliente HTTP | Consume la API self-service (listado, detalle, replay). |
| Notification Service | Expone REST, valida ownership y suscripción, orquesta entrega webhook. |
| Webhook del cliente | Endpoint HTTPS externo configurado para recibir el payload JSON. |
| `notification_events.json` | Fuente semilla de eventos al iniciar la aplicación. |
| Configuración YAML | Define webhooks, suscripciones y parámetros de reintento. |
| Equipo de monitoreo | Revisa logs (`notifications.delivery`) para desviaciones y reclamos. |

### 2.2 Diagrama de contexto (C4 nivel 1)

Los diagramas Mermaid listos para copiar a slides o herramientas C4 están en [`design-diagrams.md`](../03-diagramas/design-diagrams.md) (sección 1 — contexto).

---

## 3. Vista de contenedores y componentes

La solución sigue **arquitectura hexagonal**: el dominio y los casos de uso no dependen de `RestClient`, controladores Spring, formato JSON del archivo ni del mecanismo de almacenamiento.

### 3.1 Contenedor

Un único despliegue: aplicación **Spring Boot** (JAR) que expone la API y ejecuta entregas según configuración.

### 3.2 Estructura de paquetes (resumen)

Raíz lógica: `com.testprogramacion.notifications`.

- **`domain`:** modelo (`NotificationEvent`, `DeliveryStatus`), excepciones de dominio, puertos salientes (`NotificationEventRepository`, `WebhookDeliveryPort`, `SubscriptionValidationPort`, `DeliveryAttemptLoggerPort`).
- **`application.usecase`:** `ListNotificationEventsUseCase`, `GetNotificationEventUseCase`, `DeliverNotificationUseCase`, `ReplayNotificationEventUseCase`.
- **`infrastructure`:** REST (`NotificationEventController`, DTOs, `GlobalExceptionHandler`), repositorio en memoria, loader JSON, adaptador webhook (`HttpWebhookDeliveryAdapter`), validación de suscripción en memoria, observabilidad (`DeliveryAttemptLoggerAdapter`), clases `@ConfigurationProperties` y arranque opcional de entregas (`NotificationDeliveryStartup`).

La lista anterior es representativa; el código incluye subpaquetes (`config`, `rest`, `repository`, `webhook`, `loader`, `observability`).

### 3.3 Componentes por capa (resumen)

| Capa | Ejemplos |
|------|-----------|
| Dominio | Entidad, enum, interfaces de puerto, reglas de negocio encapsuladas. |
| Aplicación | Orquestación: listar con filtros, obtener por id, entregar, replay. |
| Infraestructura | Adaptadores de entrada (REST) y salida (HTTP, almacenamiento, logs, YAML). |

---

## 4. Flujos clave

### 4.1 Consulta de eventos

**Endpoint:** `GET /notification_events`

1. El cliente envía obligatoriamente `client_id` y opcionalmente `delivery_status`, `from`, `to`, `page`, `size`.
2. El controlador valida parámetros (paginación, enum de estado, instantes ISO-8601; si vienen `from` y `to` y `from` es posterior a `to`, responde **400**).
3. El caso de uso obtiene eventos del repositorio por cliente y aplica filtros: estado de entrega; **rango de fechas sobre `createdAt`** (ver ADR-09).
4. Se ordena (por fecha de creación y desempate) y se pagina en memoria.
5. Respuesta 200 con `content`, `totalElements`, `totalPages`, `page`, `size`.

### 4.2 Consulta de evento por ID

**Endpoint:** `GET /notification_events/{notification_event_id}`

- Si el evento no existe **o** pertenece a otro cliente → **404** (decisión de privacidad; ADR-05).
- Si pertenece al cliente → 200 con el detalle.

### 4.3 Entrega webhook con reintento

1. Validar suscripción para el par (`client_id`, tipo de evento).
2. Resolver URL **solo** desde configuración; esquema HTTPS y coincidencia exacta con allowlist por cliente.
3. `POST` JSON al webhook; registrar cada intento en el logger dedicado.
4. Respuesta **2xx** → estado **COMPLETED** y persistencia; en caso contrario reintentar hasta agotar política → **FAILED** y persistencia.

La estrategia es **sincrónica** en el hilo de ejecución del caso de uso (defendible en el case; en producción, colas y workers).

### 4.4 Replay

**Endpoint:** `POST /notification_events/{notification_event_id}/replay`

- Solo si el estado actual es **FAILED**; en otro caso **409**.
- Requiere suscripción activa; sin ella, **400** según el manejo actual de errores.
- Misma regla de 404 por ownership que el GET por id.
- Queda trazabilidad en el logger operativo.

---

## 5. Escalabilidad

### 5.1 Limitaciones actuales

Repositorio en memoria y entrega sincrónica: adecuado para el ejercicio y demos, no para alto volumen ni múltiples instancias con estado compartido sin backend externo.

### 5.2 Evolución hacia producción

Desacoplar generación de eventos de la entrega: **Outbox / event store** → cola (SQS, Kafka, etc.) → **workers** que escalan por carga y aíslan clientes lentos.

### 5.3 Patrón Outbox (referencia)

Garantiza consistencia entre la transacción de negocio y el registro “pendiente de notificar”. Fuera del alcance del código actual; descrito como evolución.

---

## 6. Resiliencia

### 6.1 Timeouts

El cliente HTTP configura timeouts de conexión y lectura por intento para no bloquear recursos indefinidamente.

### 6.2 Idempotencia

Los receptores de webhook deberían tratar **`event_id`** como clave idempotente: los reintentos pueden repetir entregas ya procesadas si la respuesta HTTP se perdió.

### 6.3 Dead letter queue

En producción, una DLQ conserva fallos definitivos. En este alcance, el equivalente es el estado **FAILED** en el repositorio más evidencia en logs.

### 6.4 Degradación

Un webhook caído no debe tumbar la API para otros clientes: el evento afectado termina en **FAILED** y puede solicitarse **replay** posteriormente.

---

## 7. Observabilidad

### 7.1 Logger operativo

Logger: **`notifications.delivery`** (nivel configurable en `application.yml`).

### 7.2 Eventos de log (conceptuales)

| Evento / intención | Descripción |
|--------------------|-------------|
| Inicio de intento | Correlación por `event_id`, `client_id`, número de intento. |
| Fallo de intento | Error de red o HTTP no exitoso. |
| Entrega completada | Respuesta 2xx del webhook. |
| Entrega agotada | Todos los reintentos fallidos. |
| Replay | Solicitud, éxito, rechazo (estado no FAILED o sin suscripción). |

No se registra el cuerpo completo del contenido sensible del evento en claro extendido; se evitan secretos en logs.

### 7.3 Evolución productiva

Métricas (Prometheus), dashboards, alertas y tracing OpenTelemetry; ver [`architecture.md`](../02-sistema/architecture.md).

---

## 8. Seguridad (OWASP Top 10)

Resumen alineado con [`security.md`](../02-sistema/security.md):

| Riesgo | Mitigación en la solución | Nota producción |
|--------|---------------------------|-----------------|
| **A01 — Broken Access Control** | `client_id` obligatorio; listados filtrados por cliente; **404** igual si el id no aplica al cliente. | OAuth2 / mTLS / tokens por tenant. |
| **A03 — Injection** | Validación de enum y de instantes; sin SQL en el módulo. | Consultas parametrizadas al persistir en BD. |
| **A05 — Security Misconfiguration** | `GlobalExceptionHandler` con respuestas de error **breves**; sin stack trace al cliente. | Perfiles `prod`, Actuator protegido, cabeceras HTTP. |
| **A10 — SSRF** | Solo HTTPS; URL solo desde YAML; allowlist exacta por cliente; timeouts. | Bloqueo RFC1918, validación DNS, egress controlado. |

El case pide al menos tres riesgos; este documento incluye cuatro para robustez del análisis.

---

## 9. Riesgos y trade-offs

### 9.1 Riesgo principal

**Confianza en `client_id` como query parameter** sin autenticación fuerte: cualquier caller que conozca o adivine identificadores puede consultar o intentar replay dentro del modelo actual.

### 9.2 Mitigación estructural

En producción, el `client_id` de la petición debe derivarse de una **identidad autenticada**, no de un parámetro libre del caller.

Otros trade-offs: backoff con `Thread.sleep` (simplicidad vs. uso de hilos); memoria volátil (simplicidad vs. durabilidad).

---

## 10. Cierre

### 10.1 Resumen de decisiones

- Hexagonal con puertos claros.
- Memoria + JSON semilla para el case.
- Webhooks y suscripciones por configuración.
- Reintentos manuales documentados (ADR-04).
- Filtro de fechas del listado sobre **creación** (`createdAt`), alineado al case en inglés (ADR-09).

### 10.2 Preguntas esperadas del panel

- Por qué **404** y no **403** para recurso ajeno.
- Por qué **replay** solo en **FAILED**.
- Evolución hacia **cola + Outbox** sin reescribir el dominio.
- Endurecimiento de **SSRF** y **autenticación** tras una primera versión en demo.

### 10.3 Conclusión

El sistema cumple el alcance del case técnico con separación de responsabilidades clara y una ruta de evolución hacia entornos productivos descrita explícitamente.
