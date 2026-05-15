package com.testprogramacion.notifications.application.usecase;

import com.testprogramacion.notifications.domain.exception.NotificationEventNotFoundException;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;

public final class GetNotificationEventUseCase {

    private final NotificationEventRepository notificationEventRepository;

    public GetNotificationEventUseCase(NotificationEventRepository notificationEventRepository) {
        this.notificationEventRepository = notificationEventRepository;
    }

    public NotificationEvent execute(String eventId, String clientId) {
        NotificationEvent event = notificationEventRepository
                .findById(eventId)
                .orElseThrow(() -> new NotificationEventNotFoundException(eventId));

        if (!event.belongsTo(clientId)) {
            throw new NotificationEventNotFoundException(eventId);
        }
        return event;
    }
}
