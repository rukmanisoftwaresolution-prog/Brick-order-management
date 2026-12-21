package com.brickworks.notification;

public record PaymentReminderProviderResult(boolean accepted, String providerReference, String providerResponse) {
}
