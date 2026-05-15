package com.testprogramacion.notifications.infrastructure.rest.dto;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;

import java.time.Instant;

public final class NotificationEventResponse {

    private final String eventId;
    private final String eventType;
    private final String content;
    private final Instant createdAt;
    private final Instant deliveryDate;
    private final DeliveryStatus deliveryStatus;
    private final String clientId;

    public NotificationEventResponse(
            String eventId,
            String eventType,
            String content,
            Instant createdAt,
            Instant deliveryDate,
            DeliveryStatus deliveryStatus,
            String clientId) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.content = content;
        this.createdAt = createdAt;
        this.deliveryDate = deliveryDate;
        this.deliveryStatus = deliveryStatus;
        this.clientId = clientId;
    }

    public static NotificationEventResponse from(NotificationEvent event) {
        return new NotificationEventResponse(
                event.getEventId(),
                event.getEventType(),
                event.getContent(),
                event.getCreatedAt(),
                event.getDeliveryDate(),
                event.getDeliveryStatus(),
                event.getClientId());
    }

    public String getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getContent() {
        return content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDeliveryDate() {
        return deliveryDate;
    }

    public DeliveryStatus getDeliveryStatus() {
        return deliveryStatus;
    }

    public String getClientId() {
        return clientId;
    }
}
