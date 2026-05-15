package com.testprogramacion.notifications.infrastructure.repository;

import com.testprogramacion.notifications.domain.exception.SubscriptionNotFoundException;
import com.testprogramacion.notifications.domain.port.out.SubscriptionValidationPort;
import com.testprogramacion.notifications.infrastructure.config.SubscriptionsProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InMemorySubscriptionValidationAdapter implements SubscriptionValidationPort {

    private final SubscriptionsProperties subscriptionsProperties;

    public InMemorySubscriptionValidationAdapter(SubscriptionsProperties subscriptionsProperties) {
        this.subscriptionsProperties = subscriptionsProperties;
    }

    @Override
    public void ensureSubscribed(String clientId, String eventType) {
        List<String> types = subscriptionsProperties.eventTypesFor(clientId);
        if (types.isEmpty()) {
            throw new SubscriptionNotFoundException(clientId, eventType);
        }
        if (types.contains("*")) {
            return;
        }
        if (!types.contains(eventType)) {
            throw new SubscriptionNotFoundException(clientId, eventType);
        }
    }
}
