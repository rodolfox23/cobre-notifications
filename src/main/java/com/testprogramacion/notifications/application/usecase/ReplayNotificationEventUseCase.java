package com.testprogramacion.notifications.application.usecase;

import com.testprogramacion.notifications.domain.exception.InvalidNotificationReplayException;
import com.testprogramacion.notifications.domain.exception.NotificationEventNotFoundException;
import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.DeliveryAttemptLoggerPort;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;
import com.testprogramacion.notifications.domain.port.out.SubscriptionValidationPort;
import com.testprogramacion.notifications.domain.port.out.WebhookDeliveryPort;

public final class ReplayNotificationEventUseCase {

    private final NotificationEventRepository notificationEventRepository;
    private final SubscriptionValidationPort subscriptionValidationPort;
    private final WebhookDeliveryPort webhookDeliveryPort;
    private final DeliveryAttemptLoggerPort deliveryAttemptLoggerPort;

    public ReplayNotificationEventUseCase(
            NotificationEventRepository notificationEventRepository,
            SubscriptionValidationPort subscriptionValidationPort,
            WebhookDeliveryPort webhookDeliveryPort,
            DeliveryAttemptLoggerPort deliveryAttemptLoggerPort) {
        this.notificationEventRepository = notificationEventRepository;
        this.subscriptionValidationPort = subscriptionValidationPort;
        this.webhookDeliveryPort = webhookDeliveryPort;
        this.deliveryAttemptLoggerPort = deliveryAttemptLoggerPort;
    }

    public NotificationEvent execute(String eventId, String clientId) {
        NotificationEvent event = notificationEventRepository
                .findById(eventId)
                .orElseThrow(() -> new NotificationEventNotFoundException(eventId));

        if (!event.belongsTo(clientId)) {
            throw new NotificationEventNotFoundException(eventId);
        }
        if (event.getDeliveryStatus() != DeliveryStatus.FAILED) {
            throw new InvalidNotificationReplayException(eventId, event.getDeliveryStatus());
        }

        DeliveryStatus previous = event.getDeliveryStatus();
        subscriptionValidationPort.ensureSubscribed(event.getClientId(), event.getEventType());
        DeliveryStatus next = webhookDeliveryPort.deliver(event);
        event.updateDeliveryStatus(next);
        notificationEventRepository.save(event);
        deliveryAttemptLoggerPort.logReplay(eventId, clientId, previous, next);
        return notificationEventRepository.findById(eventId).orElseThrow();
    }
}
