package com.testprogramacion.notifications.application.usecase;

import com.testprogramacion.notifications.domain.exception.NotificationEventNotFoundException;
import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;
import com.testprogramacion.notifications.domain.port.out.SubscriptionValidationPort;
import com.testprogramacion.notifications.domain.port.out.WebhookDeliveryPort;

public final class DeliverNotificationUseCase {

    private final NotificationEventRepository notificationEventRepository;
    private final SubscriptionValidationPort subscriptionValidationPort;
    private final WebhookDeliveryPort webhookDeliveryPort;

    public DeliverNotificationUseCase(
            NotificationEventRepository notificationEventRepository,
            SubscriptionValidationPort subscriptionValidationPort,
            WebhookDeliveryPort webhookDeliveryPort) {
        this.notificationEventRepository = notificationEventRepository;
        this.subscriptionValidationPort = subscriptionValidationPort;
        this.webhookDeliveryPort = webhookDeliveryPort;
    }

    public DeliveryStatus execute(String eventId) {
        NotificationEvent event = notificationEventRepository
                .findById(eventId)
                .orElseThrow(() -> new NotificationEventNotFoundException(eventId));

        subscriptionValidationPort.ensureSubscribed(event.getClientId(), event.getEventType());
        DeliveryStatus result = webhookDeliveryPort.deliver(event);
        event.updateDeliveryStatus(result);
        notificationEventRepository.save(event);
        return result;
    }
}
