package com.testprogramacion.notifications.domain.model;

import java.time.Instant;
import java.util.Objects;

public final class NotificationEvent {

    private final String eventId;
    private final String eventType;
    private final String content;
    private final Instant createdAt;
    private final Instant deliveryDate;
    private final String clientId;
    private DeliveryStatus deliveryStatus;

    public NotificationEvent(
            String eventId,
            String eventType,
            String content,
            Instant createdAt,
            Instant deliveryDate,
            DeliveryStatus deliveryStatus,
            String clientId) {
        this.eventId = Objects.requireNonNull(eventId);
        this.eventType = Objects.requireNonNull(eventType);
        this.content = Objects.requireNonNull(content);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.deliveryDate = Objects.requireNonNull(deliveryDate);
        this.deliveryStatus = Objects.requireNonNull(deliveryStatus);
        this.clientId = Objects.requireNonNull(clientId);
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

    public boolean belongsTo(String clientId) {
        return this.clientId.equals(clientId);
    }

    public void updateDeliveryStatus(DeliveryStatus deliveryStatus) {
        this.deliveryStatus = Objects.requireNonNull(deliveryStatus);
    }
}
