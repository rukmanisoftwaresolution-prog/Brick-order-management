package com.brickworks.notification;

import com.brickworks.common.IntegrationUnavailableException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class SmsPaymentReminderProvider implements PaymentReminderProvider {
    private final String accountSid;
    private final String authToken;
    private final String fromNumber;

    public SmsPaymentReminderProvider(
            @Value("${notification.sms.account-sid:}") String accountSid,
            @Value("${notification.sms.auth-token:}") String authToken,
            @Value("${notification.sms.from-number:}") String fromNumber) {
        this.accountSid = accountSid.trim();
        this.authToken = authToken.trim();
        this.fromNumber = fromNumber.trim();
    }

    @Override
    public boolean supports(PaymentReminderChannel channel) {
        return channel == PaymentReminderChannel.SMS;
    }

    @Override
    public boolean isConfigured() {
        return !accountSid.isBlank() && !authToken.isBlank() && !fromNumber.isBlank();
    }

    @Override
    public PaymentReminderProviderResult send(PaymentReminderMessage message) {
        if (!isConfigured()) {
            throw new IntegrationUnavailableException("SMS configuration is incomplete.");
        }
        if (!message.destination().trim().matches("\\+?[0-9]{7,15}")) {
            throw new IntegrationUnavailableException("SMS reminders cannot be sent because the customer phone number is invalid.");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", message.destination());
        form.add("From", fromNumber);
        form.add("Body", message.message());
        String credentials = Base64.getEncoder()
                .encodeToString((accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));
        try {
            String response = RestClient.create()
                    .post()
                    .uri("https://api.twilio.com/2010-04-01/Accounts/" + accountSid + "/Messages.json")
                    .header("Authorization", "Basic " + credentials)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
            return new PaymentReminderProviderResult(true, null, response);
        } catch (RestClientResponseException ex) {
            throw new IntegrationUnavailableException("SMS provider rejected the reminder: " + ex.getStatusCode().value());
        } catch (Exception ex) {
            throw new IntegrationUnavailableException("SMS provider request failed: " + ex.getMessage());
        }
    }
}
