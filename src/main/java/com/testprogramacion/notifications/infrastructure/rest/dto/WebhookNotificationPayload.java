package com.testprogramacion.notifications.infrastructure.rest.dto;

import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class WebhookNotificationPayload {

    @JsonProperty("event_id")
    private final String eventId;

    @JsonProperty("event_type")
    private final String eventType;

    private final String content;

    @JsonProperty("delivery_date")
    private final String deliveryDate;

    @JsonProperty("client_id")
    private final String clientId;

    public WebhookNotificationPayload(
            String eventId, String eventType, String content, String deliveryDate, String clientId) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.content = content;
        this.deliveryDate = deliveryDate;
        this.clientId = clientId;
    }

    public static WebhookNotificationPayload from(NotificationEvent event) {
        return new WebhookNotificationPayload(
                event.getEventId(),
                event.getEventType(),
                event.getContent(),
                event.getDeliveryDate().toString(),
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

    public String getDeliveryDate() {
        return deliveryDate;
    }

    public String getClientId() {
        return clientId;
    }
}
