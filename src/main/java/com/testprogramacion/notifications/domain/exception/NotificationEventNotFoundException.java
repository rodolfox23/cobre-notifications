package com.testprogramacion.notifications.domain.exception;

public final class NotificationEventNotFoundException extends RuntimeException {

    private final String eventId;

    public NotificationEventNotFoundException(String eventId) {
        super("Notification event not found");
        this.eventId = eventId;
    }

    public String getEventId() {
        return eventId;
    }
}
