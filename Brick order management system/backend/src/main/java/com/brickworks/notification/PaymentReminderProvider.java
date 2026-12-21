package com.brickworks.notification;

public interface PaymentReminderProvider {
    boolean supports(PaymentReminderChannel channel);

    boolean isConfigured();

    PaymentReminderProviderResult send(PaymentReminderMessage message);
}
