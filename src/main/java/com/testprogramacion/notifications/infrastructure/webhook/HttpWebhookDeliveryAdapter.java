package com.testprogramacion.notifications.infrastructure.webhook;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.model.NotificationEvent;
import com.testprogramacion.notifications.domain.port.out.DeliveryAttemptLoggerPort;
import com.testprogramacion.notifications.domain.port.out.WebhookDeliveryPort;
import com.testprogramacion.notifications.infrastructure.config.RetryProperties;
import com.testprogramacion.notifications.infrastructure.config.WebhookProperties;
import com.testprogramacion.notifications.infrastructure.rest.dto.WebhookNotificationPayload;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;

@Component
public class HttpWebhookDeliveryAdapter implements WebhookDeliveryPort {

    private final RestClient webhookRestClient;
    private final WebhookProperties webhookProperties;
    private final RetryProperties retryProperties;
    private final DeliveryAttemptLoggerPort deliveryAttemptLoggerPort;

    public HttpWebhookDeliveryAdapter(
            RestClient webhookRestClient,
            WebhookProperties webhookProperties,
            RetryProperties retryProperties,
            DeliveryAttemptLoggerPort deliveryAttemptLoggerPort) {
        this.webhookRestClient = webhookRestClient;
        this.webhookProperties = webhookProperties;
        this.retryProperties = retryProperties;
        this.deliveryAttemptLoggerPort = deliveryAttemptLoggerPort;
    }

    @Override
    public DeliveryStatus deliver(NotificationEvent event) {
        String rawUrl = webhookProperties.getClients().get(event.getClientId());
        if (rawUrl == null || rawUrl.isBlank()) {
            deliveryAttemptLoggerPort.logDeliveryFailure(
                    event.getEventId(), event.getClientId(), "webhook_not_configured", 1);
            deliveryAttemptLoggerPort.logDeliveryExhausted(event.getEventId(), event.getClientId(), 1);
            return DeliveryStatus.FAILED;
        }

        URI target;
        try {
            target = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            deliveryAttemptLoggerPort.logDeliveryFailure(
                    event.getEventId(), event.getClientId(), "invalid_webhook_uri", 1);
            deliveryAttemptLoggerPort.logDeliveryExhausted(event.getEventId(), event.getClientId(), 1);
            return DeliveryStatus.FAILED;
        }

        if (!"https".equalsIgnoreCase(target.getScheme())) {
            deliveryAttemptLoggerPort.logDeliveryFailure(
                    event.getEventId(), event.getClientId(), "webhook_not_https", 1);
            deliveryAttemptLoggerPort.logDeliveryExhausted(event.getEventId(), event.getClientId(), 1);
            return DeliveryStatus.FAILED;
        }

        if (!isAllowlisted(rawUrl.trim())) {
            deliveryAttemptLoggerPort.logDeliveryFailure(
                    event.getEventId(), event.getClientId(), "webhook_url_not_allowlisted", 1);
            deliveryAttemptLoggerPort.logDeliveryExhausted(event.getEventId(), event.getClientId(), 1);
            return DeliveryStatus.FAILED;
        }

        WebhookNotificationPayload payload = WebhookNotificationPayload.from(event);
        String descriptor = target.getHost() == null ? "unknown-host" : target.getHost();

        int maxRetries = retryProperties.getMaxRetries();
        int totalAttempts = 1 + maxRetries;
        Duration backoff = retryProperties.getInitialBackoff();

        for (int attempt = 1; attempt <= totalAttempts; attempt++) {
            try {
                ResponseEntity<Void> response = webhookRestClient
                        .post()
                        .uri(target)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity();

                if (response.getStatusCode().is2xxSuccessful()) {
                    deliveryAttemptLoggerPort.logDeliveryAttempt(
                            event.getEventId(),
                            event.getClientId(),
                            attempt,
                            descriptor,
                            "http_" + response.getStatusCode().value());
                    deliveryAttemptLoggerPort.logDeliveryCompleted(
                            event.getEventId(), event.getClientId(), attempt);
                    return DeliveryStatus.COMPLETED;
                }

                String reason = "http_" + response.getStatusCode().value();
                deliveryAttemptLoggerPort.logDeliveryAttempt(
                        event.getEventId(), event.getClientId(), attempt, descriptor, reason);
                deliveryAttemptLoggerPort.logDeliveryFailure(
                        event.getEventId(), event.getClientId(), reason, attempt);
            } catch (RestClientException ex) {
                deliveryAttemptLoggerPort.logDeliveryAttempt(
                        event.getEventId(),
                        event.getClientId(),
                        attempt,
                        descriptor,
                        "client_error");
                deliveryAttemptLoggerPort.logDeliveryFailure(
                        event.getEventId(), event.getClientId(), "client_error", attempt);
            }

            if (attempt < totalAttempts) {
                sleepQuietly(backoff);
                backoff = backoff.multipliedBy(2);
            }
        }

        deliveryAttemptLoggerPort.logDeliveryExhausted(event.getEventId(), event.getClientId(), totalAttempts);
        return DeliveryStatus.FAILED;
    }

    private boolean isAllowlisted(String url) {
        return webhookProperties.getClients().values().stream()
                .anyMatch(candidate -> candidate != null && candidate.trim().equals(url));
    }

    private static void sleepQuietly(Duration backoff) {
        try {
            Thread.sleep(backoff.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
