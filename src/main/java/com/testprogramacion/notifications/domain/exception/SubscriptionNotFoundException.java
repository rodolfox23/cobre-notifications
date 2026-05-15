package com.testprogramacion.notifications.domain.exception;

public final class SubscriptionNotFoundException extends RuntimeException {

    private final String clientId;
    private final String eventType;

    public SubscriptionNotFoundException(String clientId, String eventType) {
        super("No active subscription for client and event type");
        this.clientId = clientId;
        this.eventType = eventType;
    }

    public String getClientId() {
        return clientId;
    }

    public String getEventType() {
        return eventType;
    }
}
