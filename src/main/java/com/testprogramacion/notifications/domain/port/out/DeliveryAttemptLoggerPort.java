package com.testprogramacion.notifications.domain.port.out;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;

public interface DeliveryAttemptLoggerPort {

    void logDeliveryAttempt(
            String eventId,
            String clientId,
            int attemptNumber,
            String webhookDescriptor,
            String outcomeSummary);

    void logDeliveryFailure(String eventId, String clientId, String reason, int attemptNumber);

    void logDeliveryCompleted(String eventId, String clientId, int successfulAttemptNumber);

    void logDeliveryExhausted(String eventId, String clientId, int totalAttempts);

    void logReplay(String eventId, String clientId, DeliveryStatus previous, DeliveryStatus current);
}
