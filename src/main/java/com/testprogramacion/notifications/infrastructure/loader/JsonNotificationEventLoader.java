package com.testprogramacion.notifications.infrastructure.loader;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;
import com.testprogramacion.notifications.infrastructure.config.NotificationEventsResourceProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.Instant;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class JsonNotificationEventLoader implements ApplicationRunner {

    private final ObjectMapper objectMapper;
    private final ResourceLoader resourceLoader;
    private final NotificationEventsResourceProperties resourceProperties;
    private final NotificationEventRepository notificationEventRepository;

    public JsonNotificationEventLoader(
            ObjectMapper objectMapper,
            ResourceLoader resourceLoader,
            NotificationEventsResourceProperties resourceProperties,
            NotificationEventRepository notificationEventRepository) {
        this.objectMapper = objectMapper;
        this.resourceLoader = resourceLoader;
        this.resourceProperties = resourceProperties;
        this.notificationEventRepository = notificationEventRepository;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Resource resource = resourceLoader.getResource(resourceProperties.getResource());
        try (InputStream inputStream = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(inputStream);
            for (JsonNode node : root.get("events")) {
                Instant delivery = Instant.parse(text(node, "delivery_date"));
                Instant created = createdAtOr(node, delivery);
                NotificationEvent event = new NotificationEvent(
                        text(node, "event_id"),
                        text(node, "event_type"),
                        text(node, "content"),
                        created,
                        delivery,
                        DeliveryStatus.valueOf(text(node, "delivery_status").toUpperCase()),
                        text(node, "client_id"));
                notificationEventRepository.save(event);
            }
        }
    }

    private static Instant createdAtOr(JsonNode node, Instant deliveryFallback) {
        JsonNode raw = node.get("created_at");
        if (raw == null || raw.isNull() || raw.asText().isBlank()) {
            return deliveryFallback;
        }
        return Instant.parse(raw.asText());
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new IllegalStateException("Missing field " + field);
        }
        return value.asText();
    }
}
