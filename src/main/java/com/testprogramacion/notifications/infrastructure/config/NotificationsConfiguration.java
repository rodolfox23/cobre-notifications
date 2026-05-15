package com.testprogramacion.notifications.infrastructure.config;

import com.testprogramacion.notifications.application.usecase.DeliverNotificationUseCase;
import com.testprogramacion.notifications.application.usecase.GetNotificationEventUseCase;
import com.testprogramacion.notifications.application.usecase.ListNotificationEventsUseCase;
import com.testprogramacion.notifications.application.usecase.ReplayNotificationEventUseCase;
import com.testprogramacion.notifications.domain.port.out.NotificationEventRepository;
import com.testprogramacion.notifications.domain.port.out.DeliveryAttemptLoggerPort;
import com.testprogramacion.notifications.domain.port.out.SubscriptionValidationPort;
import com.testprogramacion.notifications.domain.port.out.WebhookDeliveryPort;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({
    WebhookProperties.class,
    RetryProperties.class,
    SubscriptionsProperties.class,
    NotificationEventsResourceProperties.class,
    NotificationDeliveryProperties.class
})
public class NotificationsConfiguration {

    @Bean
    public RestClient webhookRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        return RestClient.builder().requestFactory(factory).build();
    }

    @Bean
    public ListNotificationEventsUseCase listNotificationEventsUseCase(NotificationEventRepository repository) {
        return new ListNotificationEventsUseCase(repository);
    }

    @Bean
    public GetNotificationEventUseCase getNotificationEventUseCase(NotificationEventRepository repository) {
        return new GetNotificationEventUseCase(repository);
    }

    @Bean
    public DeliverNotificationUseCase deliverNotificationUseCase(
            NotificationEventRepository repository,
            SubscriptionValidationPort subscriptionValidationPort,
            WebhookDeliveryPort webhookDeliveryPort) {
        return new DeliverNotificationUseCase(repository, subscriptionValidationPort, webhookDeliveryPort);
    }

    @Bean
    public ReplayNotificationEventUseCase replayNotificationEventUseCase(
            NotificationEventRepository repository,
            SubscriptionValidationPort subscriptionValidationPort,
            WebhookDeliveryPort webhookDeliveryPort,
            DeliveryAttemptLoggerPort deliveryAttemptLoggerPort) {
        return new ReplayNotificationEventUseCase(
                repository, subscriptionValidationPort, webhookDeliveryPort, deliveryAttemptLoggerPort);
    }
}
