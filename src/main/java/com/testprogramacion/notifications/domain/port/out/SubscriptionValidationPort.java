package com.testprogramacion.notifications.domain.port.out;

public interface SubscriptionValidationPort {

    void ensureSubscribed(String clientId, String eventType);
}
