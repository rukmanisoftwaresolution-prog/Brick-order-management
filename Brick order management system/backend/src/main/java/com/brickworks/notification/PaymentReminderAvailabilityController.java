package com.brickworks.notification;

import com.brickworks.common.ApiResponse;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payment-reminders")
public class PaymentReminderAvailabilityController {
    private final PaymentReminderService service;

    public PaymentReminderAvailabilityController(PaymentReminderService service) {
        this.service = service;
    }

    @GetMapping("/availability")
    public ResponseEntity<ApiResponse<Map<PaymentReminderChannel, Boolean>>> availability() {
        return ResponseEntity.ok(ApiResponse.ok("Payment reminder provider availability loaded.", service.availability()));
    }
}
