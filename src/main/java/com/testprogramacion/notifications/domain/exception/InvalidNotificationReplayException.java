package com.testprogramacion.notifications.domain.exception;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;

public final class InvalidNotificationReplayException extends RuntimeException {

    private final String eventId;
    private final DeliveryStatus currentStatus;

    public InvalidNotificationReplayException(String eventId, DeliveryStatus currentStatus) {
        super("Replay is only allowed when delivery status is FAILED");
        this.eventId = eventId;
        this.currentStatus = currentStatus;
    }

    public String getEventId() {
        return eventId;
    }

    public DeliveryStatus getCurrentStatus() {
        return currentStatus;
    }
}
