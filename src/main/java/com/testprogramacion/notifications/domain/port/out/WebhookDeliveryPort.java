package com.testprogramacion.notifications.domain.port.out;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;

public interface WebhookDeliveryPort {

    DeliveryStatus deliver(NotificationEvent event);
}
