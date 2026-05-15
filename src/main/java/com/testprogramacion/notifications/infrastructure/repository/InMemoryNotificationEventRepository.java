package com.testprogramacion.notifications.infrastructure.repository;

import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryNotificationEventRepository implements NotificationEventRepository {

    private final ConcurrentHashMap<String, NotificationEvent> store = new ConcurrentHashMap<>();

    @Override
    public Optional<NotificationEvent> findById(String eventId) {
        NotificationEvent found = store.get(eventId);
        return found == null ? Optional.empty() : Optional.of(copyOf(found));
    }

    @Override
    public List<NotificationEvent> findAllByClientId(String clientId) {
        List<NotificationEvent> result = new ArrayList<>();
        for (NotificationEvent event : store.values()) {
            if (event.getClientId().equals(clientId)) {
                result.add(copyOf(event));
            }
        }
        return result;
    }

    @Override
    public void save(NotificationEvent event) {
        store.put(event.getEventId(), copyOf(event));
    }

    @Override
    public Collection<NotificationEvent> findAll() {
        List<NotificationEvent> result = new ArrayList<>();
        for (NotificationEvent event : store.values()) {
            result.add(copyOf(event));
        }
        return result;
    }

    private static NotificationEvent copyOf(NotificationEvent source) {
        return new NotificationEvent(
                source.getEventId(),
                source.getEventType(),
                source.getContent(),
                source.getCreatedAt(),
                source.getDeliveryDate(),
                source.getDeliveryStatus(),
                source.getClientId());
    }
}
