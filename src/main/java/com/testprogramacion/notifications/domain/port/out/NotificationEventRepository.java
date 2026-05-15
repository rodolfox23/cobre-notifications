package com.testprogramacion.notifications.domain.port.out;

import com.testprogramacion.notifications.domain.model.NotificationEvent;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NotificationEventRepository {

    Optional<NotificationEvent> findById(String eventId);

    List<NotificationEvent> findAllByClientId(String clientId);

    void save(NotificationEvent event);

    Collection<NotificationEvent> findAll();
}
