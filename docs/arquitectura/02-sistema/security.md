# Seguridad

Esta API expone consulta y replay de eventos por `client_id` sin autenticación fuerte en este alcance. A continuación riesgos OWASP aplicables y mitigaciones implementadas o recomendadas.

## 1. Broken Access Control

Un actor podría intentar enumerar u obtener eventos de otro cliente manipulando `client_id` o ids de evento.

**Mitigaciones en esta solución**

- `client_id` obligatorio en todos los endpoints de notificaciones.
- Listados filtrados estrictamente por `client_id`.
- `GET` y `replay` devuelven **404** cuando el evento no pertenece al cliente (no se filtra existencia entre clientes).

**Producción**

- Autenticación y autorización reales (OAuth2, mTLS, tokens por tenant) mapeando identidades a `client_id` del lado servidor.

## 2. Injection

Parámetros como `delivery_status`, `from`, `to`, `notification_event_id` o `client_id` pueden manipularse desde el cliente.

**Mitigaciones en esta solución**

- `delivery_status` validado contra enum (`COMPLETED` / `FAILED`).
- `from` / `to` parseados como `Instant` con error controlado (`400`).
- Sin SQL dinámico en el módulo de notificaciones (repositorio en memoria).

**Producción**

- Consultas parametrizadas y límites estrictos al integrar base de datos.

## 3. Security Misconfiguration

Riesgo de exponer trazas internas, endpoints administrativos o información de depuración.

**Mitigaciones en esta solución**

- `GlobalExceptionHandler` devuelve respuestas JSON **breves** (`message`) para errores esperados y un `500` genérico para fallos no previstos sin adjuntar stack traces al cliente.

**Producción**

- Endurecer perfiles (`prod`), deshabilitar Swagger público, proteger Actuator y cabeceras de seguridad HTTP.

## 4. Server-Side Request Forgery (SSRF)

El servidor invoca URLs externas (webhooks). Una URL maliciosa podría apuntar a redes internas.

**Mitigaciones en esta solución**

- Solo esquema **HTTPS**.
- URLs tomadas exclusivamente de configuración controlada por operaciones.
- Allowlist: la URL usada debe coincidir exactamente con una entrada del mapa de clientes.
- Timeouts de conexión y lectura en el cliente HTTP.

**Producción**

- Allowlist por dominio, bloqueo de rangos RFC1918/link-local, validación DNS rebinding y egress proxy dedicado.
