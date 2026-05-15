package com.testprogramacion.notifications.infrastructure.observability;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.port.out.DeliveryAttemptLoggerPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class DeliveryAttemptLoggerAdapter implements DeliveryAttemptLoggerPort {

    private static final Logger log = LoggerFactory.getLogger("notifications.delivery");

    @Override
    public void logDeliveryAttempt(
            String eventId,
            String clientId,
            int attemptNumber,
            String webhookDescriptor,
            String outcomeSummary) {
        log.info(
                "delivery_attempt event_id={} client_id={} attempt={} target={} outcome={}",
                eventId,
                clientId,
                attemptNumber,
                webhookDescriptor,
                outcomeSummary);
    }

    @Override
    public void logDeliveryFailure(String eventId, String clientId, String reason, int attemptNumber) {
        log.warn(
                "delivery_attempt_failed event_id={} client_id={} attempt={} reason={}",
                eventId,
                clientId,
                attemptNumber,
                reason);
    }

    @Override
    public void logDeliveryCompleted(String eventId, String clientId, int successfulAttemptNumber) {
        log.info(
                "delivery_completed event_id={} client_id={} successful_attempt={}",
                eventId,
                clientId,
                successfulAttemptNumber);
    }

    @Override
    public void logDeliveryExhausted(String eventId, String clientId, int totalAttempts) {
        log.warn(
                "delivery_failed_final event_id={} client_id={} total_attempts={}",
                eventId,
                clientId,
                totalAttempts);
    }

    @Override
    public void logReplay(String eventId, String clientId, DeliveryStatus previous, DeliveryStatus current) {
        log.info(
                "delivery_replay event_id={} client_id={} previous_status={} final_status={}",
                eventId,
                clientId,
                previous,
                current);
    }
}
