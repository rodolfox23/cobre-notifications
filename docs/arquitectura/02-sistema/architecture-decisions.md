# Decisiones de arquitectura (ADR)

## ADR-01 — Arquitectura hexagonal para `notifications`

**Contexto** — Se requería separar reglas de negocio de detalles de transporte y almacenamiento.

**Decisión** — Paquetes `domain`, `application`, `infrastructure` con puertos salientes en dominio y adaptadores en infraestructura.

**Consecuencias** — Mayor número de clases; a cambio, pruebas y evolución por capas más claras.

## ADR-02 — Repositorio en memoria

**Contexto** — El caso no exige persistencia externa para eventos.

**Decisión** — `ConcurrentHashMap` detrás de `NotificationEventRepository`.

**Consecuencias** — Simple y suficiente para demo; no sobrevive a reinicios con estado mutado salvo reconfiguración.

## ADR-03 — JSON como fuente inicial

**Contexto** — Carga determinística de datos semilla.

**Decisión** — `notification_events.json` en `classpath` leído al iniciar.

**Consecuencias** — Fácil de versionar; no apto por sí solo para altas tasas de escritura.

## ADR-04 — Reintentos con backoff exponencial manual

**Contexto** — Requisito explícito del case: poder **defender en la presentación** el enfoque sin depender de librerías de reintentos.

**Decisión** — Bucle en el adaptador HTTP con `Thread.sleep` entre intentos.

**Consecuencias** — Ocupa un hilo durante backoff; aceptable en el alcance; en producción usar colas/workers.

## ADR-05 — 404 uniforme para ids ajenos

**Contexto** — Evitar filtrado de existencia entre clientes.

**Decisión** — Misma respuesta para “no existe” y “existe pero no pertenece al cliente solicitante”.

**Consecuencias** — Mejor privacidad; peor ergonomía para depuración sin logs internos.

## ADR-06 — Webhooks y suscripciones vía configuración

**Contexto** — Sin motor de billing/suscripciones externo.

**Decisión** — Mapas en `application.yml` (`webhooks.clients`, `subscriptions.clients`).

**Consecuencias** — Cambios requieren redeploy o refresh de configuración centralizada.

## ADR-07 — Observabilidad basada en logs

**Contexto** — Near real-time sin operar stack de métricas.

**Decisión** — Logger `notifications.delivery` con campos clave por evento.

**Consecuencias** — Correlación manual; escalar a métricas/tracing descrito en [`architecture.md`](architecture.md).

## ADR-08 — Proyecto reducido a notificaciones

**Contexto** — Código de otros módulos de ejemplo (usuarios, tareas, JWT, JPA) quedó fuera de alcance.

**Decisión** — Artefacto mínimo con `com.testprogramacion` y solo el módulo `notifications`.

**Consecuencias** — Menos dependencias y arranque más simple; sin autenticación en este repositorio.

## ADR-09 — Filtros `from` / `to` sobre fecha de creación (`createdAt`)

**Contexto** — El case *Sr Software Engineer – Notifications* pide filtrar por **fecha de creación** del evento y por `delivery_status`. Algunas versiones del documento de arquitectura en PDF (p. ej. v1.1 §1.2 y §4.1) mencionaban por error el campo **`delivery_date`** para el rango `from`/`to`.

**Decisión** — `ListNotificationEventsUseCase` aplica `from` y `to` sobre **`NotificationEvent.createdAt`** (ISO-8601). El campo `deliveryDate` solo se expone en respuestas y en el payload de webhook; no define el rango del listado. Si el JSON de carga no trae `created_at`, el loader reutiliza el instante de `delivery_date` para rellenar `createdAt` (mismo instante por defecto).

**Consecuencias** — Los documentos de arquitectura en PDF deben reflejar explícitamente **creación** / `created_at` / `createdAt` en esas secciones, no `delivery_date`, para quedar alineados con este repositorio y con el enunciado del case.

## ADR-10 — Rango `from` / `to` inválido en listado

**Contexto** — Si ambos límites temporales vienen informados y `from` es posterior a `to`, el rango es semánticamente inválido.

**Decisión** — El controlador rechaza la petición con **400 Bad Request** antes de invocar el caso de uso.

**Consecuencias** — Contrato explícito para integradores; distinto de «no hay datos» (200 con lista vacía en un rango válido).
