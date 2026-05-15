package com.testprogramacion.notifications.infrastructure.rest;

import com.testprogramacion.notifications.domain.model.DeliveryStatus;
import com.testprogramacion.notifications.domain.port.out.WebhookDeliveryPort;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class StubWebhookConfiguration {

    @Bean
    @Primary
    public WebhookDeliveryPort stubWebhookDeliveryPort() {
        return event -> DeliveryStatus.COMPLETED;
    }
}
