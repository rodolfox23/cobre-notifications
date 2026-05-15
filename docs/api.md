# API de notificaciones

Base URL: `http://localhost:8080`

Todos los endpoints requieren el query param `client_id`.

## GET `/notification_events`

Lista eventos del cliente con paginación y filtros opcionales.

### Query params

| Param | Obligatorio | Descripción |
|-------|-------------|-------------|
| `client_id` | sí | Identificador del cliente |
| `delivery_status` | no | `completed` o `failed` (case-insensitive) |
| `from` | no | Instant ISO-8601 inclusive sobre **fecha de creación** (`createdAt`) |
| `to` | no | Igual que `from` (inclusive). Si el JSON no trae `created_at`, al cargar se usa el mismo instante que `delivery_date`. Si vienen **ambos** y `from` es posterior a `to`, **400**. |
| `page` | no (default `0`) | Página base 0 |
| `size` | no (default `20`, máx `100`) | Tamaño de página |

### Respuesta 200

```json
{
  "content": [
    {
      "eventId": "EVT001",
      "eventType": "credit_card_payment",
      "content": "Credit card payment received for $150.00",
      "createdAt": "2024-03-15T09:30:22Z",
      "deliveryDate": "2024-03-15T09:30:22Z",
      "deliveryStatus": "COMPLETED",
      "clientId": "CLIENT001"
    }
  ],
  "totalElements": 4,
  "totalPages": 1,
  "page": 0,
  "size": 20
}
```

### Errores

- `400` — parámetros inválidos, paginación fuera de rango, o rango de tiempo inválido (`from` posterior a `to` cuando ambos están presentes)
- `500` — errores no controlados (respuesta genérica sin detalle interno)

## GET `/notification_events/{notification_event_id}`

Obtiene un evento por id.

### Query params

| Param | Obligatorio |
|-------|-------------|
| `client_id` | sí |

### Respuesta 200

Mismo shape que un elemento de `content` en el listado.

### Errores

- `404` — no existe o no pertenece al `client_id`
- `400` — `client_id` vacío o ausente

## POST `/notification_events/{notification_event_id}/replay`

Reintenta la entrega solo si el estado actual es `FAILED`.

### Query params

| Param | Obligatorio |
|-------|-------------|
| `client_id` | sí |

### Respuesta 200

Cuerpo: evento actualizado (mismo shape que GET unitario).

### Errores

- `404` — no existe o no pertenece al `client_id`
- `409` — el evento no está en estado `FAILED`
- `400` — sin suscripción para el par cliente/tipo, u otros parámetros inválidos
- `500` — errores no controlados

## Ejemplos rápidos

```bash
curl "http://localhost:8080/notification_events?client_id=CLIENT001&page=0&size=10"
curl "http://localhost:8080/notification_events/EVT001?client_id=CLIENT001"
curl -X POST "http://localhost:8080/notification_events/EVT003/replay?client_id=CLIENT002"
```
