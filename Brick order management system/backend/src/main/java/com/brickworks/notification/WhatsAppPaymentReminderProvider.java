package com.brickworks.notification;

import com.brickworks.common.IntegrationUnavailableException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class WhatsAppPaymentReminderProvider implements PaymentReminderProvider {
    private final String accessToken;
    private final String phoneNumberId;
    private final String apiVersion;

    public WhatsAppPaymentReminderProvider(
            @Value("${notification.whatsapp.access-token:}") String accessToken,
            @Value("${notification.whatsapp.phone-number-id:}") String phoneNumberId,
            @Value("${notification.whatsapp.api-version:v22.0}") String apiVersion) {
        this.accessToken = accessToken.trim();
        this.phoneNumberId = phoneNumberId.trim();
        this.apiVersion = apiVersion.trim();
    }

    @Override
    public boolean supports(PaymentReminderChannel channel) {
        return channel == PaymentReminderChannel.WHATSAPP;
    }

    @Override
    public boolean isConfigured() {
        return !accessToken.isBlank() && !phoneNumberId.isBlank();
    }

    @Override
    public PaymentReminderProviderResult send(PaymentReminderMessage message) {
        if (!isConfigured()) {
            throw unavailable("WhatsApp configuration is incomplete.");
        }
        String normalizedDestination = message.destination().trim();
        if (!normalizedDestination.matches("\\+?[0-9]{7,15}")) {
            throw new IntegrationUnavailableException("WHATSAPP reminders cannot be sent because the customer phone number is invalid.");
        }
        String destination = normalizedDestination.replace("+", "");
        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "to", destination,
                "type", "text",
                "text", Map.of("body", message.message()));
        try {
            String response = RestClient.create()
                    .post()
                    .uri("https://graph.facebook.com/" + apiVersion + "/" + phoneNumberId + "/messages")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return new PaymentReminderProviderResult(true, null, response);
        } catch (RestClientResponseException ex) {
            throw new IntegrationUnavailableException("WhatsApp provider rejected the reminder: " + ex.getStatusCode().value());
        } catch (Exception ex) {
            throw new IntegrationUnavailableException("WhatsApp provider request failed: " + ex.getMessage());
        }
    }

    private IntegrationUnavailableException unavailable(String detail) {
        return new IntegrationUnavailableException(detail);
    }
}
