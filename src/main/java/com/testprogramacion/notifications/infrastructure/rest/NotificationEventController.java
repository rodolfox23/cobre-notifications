package com.testprogramacion.notifications.infrastructure.rest;

import com.testprogramacion.notifications.application.usecase.GetNotificationEventUseCase;
import com.testprogramacion.notifications.application.usecase.ListNotificationEventsUseCase;
import com.testprogramacion.notifications.application.usecase.ReplayNotificationEventUseCase;
import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.infrastructure.rest.dto.NotificationEventListResponse;
import com.testprogramacion.notifications.infrastructure.rest.dto.NotificationEventResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestController
public class NotificationEventController {

    private final ListNotificationEventsUseCase listNotificationEventsUseCase;
    private final GetNotificationEventUseCase getNotificationEventUseCase;
    private final ReplayNotificationEventUseCase replayNotificationEventUseCase;

    public NotificationEventController(
            ListNotificationEventsUseCase listNotificationEventsUseCase,
            GetNotificationEventUseCase getNotificationEventUseCase,
            ReplayNotificationEventUseCase replayNotificationEventUseCase) {
        this.listNotificationEventsUseCase = listNotificationEventsUseCase;
        this.getNotificationEventUseCase = getNotificationEventUseCase;
        this.replayNotificationEventUseCase = replayNotificationEventUseCase;
    }

    @GetMapping("/notification_events")
    public NotificationEventListResponse list(
            @RequestParam("client_id") String clientId,
            @RequestParam(value = "delivery_status", required = false) String deliveryStatus,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        if (clientId.isBlank()) {
            throw new IllegalArgumentException("client_id must not be blank");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Invalid pagination");
        }

        DeliveryStatus statusFilter = null;
        if (deliveryStatus != null && !deliveryStatus.isBlank()) {
            try {
                statusFilter = DeliveryStatus.valueOf(deliveryStatus.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid delivery_status");
            }
        }

        Instant fromInstant = null;
        Instant toInstant = null;
        if (from != null && !from.isBlank()) {
            try {
                fromInstant = Instant.parse(from.trim());
            } catch (Exception ex) {
                throw new IllegalArgumentException("Invalid from instant");
            }
        }
        if (to != null && !to.isBlank()) {
            try {
                toInstant = Instant.parse(to.trim());
            } catch (Exception ex) {
                throw new IllegalArgumentException("Invalid to instant");
            }
        }
        if (fromInstant != null && toInstant != null && fromInstant.isAfter(toInstant)) {
            throw new IllegalArgumentException("Invalid time range: from must not be after to");
        }

        ListNotificationEventsUseCase.ListResult result =
                listNotificationEventsUseCase.execute(clientId, statusFilter, fromInstant, toInstant, page, size);

        List<NotificationEventResponse> mapped =
                result.content().stream().map(NotificationEventResponse::from).collect(Collectors.toList());

        int totalPages =
                result.size() == 0 ? 0 : (int) Math.ceil((double) result.totalElements() / (double) result.size());

        return new NotificationEventListResponse(mapped, result.totalElements(), totalPages, result.page(), result.size());
    }

    @GetMapping("/notification_events/{notification_event_id}")
    public NotificationEventResponse getOne(
            @PathVariable("notification_event_id") String notificationEventId,
            @RequestParam("client_id") String clientId) {
        if (clientId.isBlank()) {
            throw new IllegalArgumentException("client_id must not be blank");
        }
        NotificationEvent event = getNotificationEventUseCase.execute(notificationEventId, clientId);
        return NotificationEventResponse.from(event);
    }

    @PostMapping("/notification_events/{notification_event_id}/replay")
    public ResponseEntity<NotificationEventResponse> replay(
            @PathVariable("notification_event_id") String notificationEventId,
            @RequestParam("client_id") String clientId) {
        if (clientId.isBlank()) {
            throw new IllegalArgumentException("client_id must not be blank");
        }
        NotificationEvent updated = replayNotificationEventUseCase.execute(notificationEventId, clientId);
        return ResponseEntity.ok(NotificationEventResponse.from(updated));
    }
}
