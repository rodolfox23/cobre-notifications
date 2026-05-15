package com.testprogramacion.notifications.infrastructure.config;

import com.testprogramacion.notifications.application.usecase.DeliverNotificationUseCase;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class NotificationDeliveryStartup implements ApplicationRunner {

    private final NotificationDeliveryProperties deliveryProperties;
    private final NotificationEventRepository notificationEventRepository;
    private final DeliverNotificationUseCase deliverNotificationUseCase;

    public NotificationDeliveryStartup(
            NotificationDeliveryProperties deliveryProperties,
            NotificationEventRepository notificationEventRepository,
            DeliverNotificationUseCase deliverNotificationUseCase) {
        this.deliveryProperties = deliveryProperties;
        this.notificationEventRepository = notificationEventRepository;
        this.deliverNotificationUseCase = deliverNotificationUseCase;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!deliveryProperties.isRunOnStartup()) {
            return;
        }
        for (NotificationEvent event : notificationEventRepository.findAll()) {
            deliverNotificationUseCase.execute(event.getEventId());
        }
    }
}
