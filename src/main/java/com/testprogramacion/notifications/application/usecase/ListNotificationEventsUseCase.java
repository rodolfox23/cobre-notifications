package com.testprogramacion.notifications.application.usecase;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class ListNotificationEventsUseCase {

    private final NotificationEventRepository notificationEventRepository;

    public ListNotificationEventsUseCase(NotificationEventRepository notificationEventRepository) {
        this.notificationEventRepository = notificationEventRepository;
    }

    public ListResult execute(
            String clientId,
            DeliveryStatus deliveryStatus,
            Instant from,
            Instant to,
            int page,
            int size) {

        List<NotificationEvent> rows = new ArrayList<>(notificationEventRepository.findAllByClientId(clientId));
        rows.removeIf(event -> deliveryStatus != null && event.getDeliveryStatus() != deliveryStatus);
        if (from != null) {
            rows.removeIf(event -> event.getCreatedAt().isBefore(from));
        }
        if (to != null) {
            rows.removeIf(event -> event.getCreatedAt().isAfter(to));
        }
        rows.sort(Comparator.comparing(NotificationEvent::getCreatedAt).thenComparing(NotificationEvent::getDeliveryDate));

        long total = rows.size();
        int fromIndex = Math.min(page * size, rows.size());
        int toIndex = Math.min(fromIndex + size, rows.size());
        List<NotificationEvent> pageContent = rows.subList(fromIndex, toIndex);
        return new ListResult(pageContent, total, page, size);
    }

    public record ListResult(List<NotificationEvent> content, long totalElements, int page, int size) {
        public ListResult {
            Objects.requireNonNull(content);
        }
    }
}
