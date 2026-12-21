package com.brickworks.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "payment_reminder_history")
public class PaymentReminderHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "invoice_id", nullable = false)
    private Long invoiceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentReminderChannel channel;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "provider_reference")
    private String providerReference;

    @Column(name = "provider_response", columnDefinition = "text")
    private String providerResponse;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PaymentReminderHistory() {}

    public PaymentReminderHistory(Long customerId, Long invoiceId, PaymentReminderChannel channel,
                                  String status, String providerReference, String providerResponse) {
        this.customerId = customerId;
        this.invoiceId = invoiceId;
        this.channel = channel;
        this.status = status;
        this.providerReference = providerReference;
        this.providerResponse = providerResponse;
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public Long getInvoiceId() { return invoiceId; }
    public PaymentReminderChannel getChannel() { return channel; }
    public String getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public String getProviderResponse() { return providerResponse; }
    public Instant getCreatedAt() { return createdAt; }
}
