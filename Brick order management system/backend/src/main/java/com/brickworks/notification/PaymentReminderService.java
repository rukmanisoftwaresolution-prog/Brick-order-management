package com.brickworks.notification;

import com.brickworks.common.ConflictException;
import com.brickworks.common.IntegrationUnavailableException;
import com.brickworks.common.ResourceNotFoundException;
import com.brickworks.invoice.Invoice;
import com.brickworks.invoice.InvoiceRepository;
import com.brickworks.payment.PaymentRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PaymentReminderService {
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final List<PaymentReminderProvider> providers;
    private final PaymentReminderHistoryRepository history;

    public PaymentReminderService(InvoiceRepository invoices, PaymentRepository payments,
                                  List<PaymentReminderProvider> providers) {
        this(invoices, payments, providers, null);
    }

    @Autowired
    public PaymentReminderService(InvoiceRepository invoices, PaymentRepository payments,
                                  List<PaymentReminderProvider> providers,
                                  PaymentReminderHistoryRepository history) {
        this.invoices = invoices;
        this.payments = payments;
        this.providers = providers;
        this.history = history;
    }

    @Transactional(noRollbackFor = IntegrationUnavailableException.class)
    public void send(long customerId, PaymentReminderRequest request) {
        Invoice invoice = invoices.findById(request.invoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice " + request.invoiceId() + " was not found."));
        if (!invoice.getCustomer().getId().equals(customerId)) {
            throw new ConflictException("The selected invoice does not belong to this customer.");
        }
        String destination = invoice.getCustomer().getMobileNumber();
        if (destination == null || destination.isBlank()) {
            throw new ConflictException("The customer does not have a mobile number for reminders.");
        }

        BigDecimal paid = payments.totalSuccessfulForInvoice(invoice.getId());
        BigDecimal outstanding = invoice.getInvoiceAmount().subtract(paid).max(BigDecimal.ZERO);
        if (outstanding.signum() == 0) {
            throw new ConflictException("A payment reminder cannot be sent for a fully paid invoice.");
        }

        PaymentReminderProvider provider = providers.stream()
                .filter(candidate -> candidate.supports(request.channel()))
                .findFirst()
                .orElseThrow(() -> unavailable(request.channel()));
        if (!provider.isConfigured()) {
            throw unavailable(request.channel());
        }

        String message = "Dear " + invoice.getCustomer().getCustomerName()
                + ", invoice " + invoice.getInvoiceNumber()
                + " is for ₹" + invoice.getInvoiceAmount().toPlainString()
                + ". Paid: ₹" + paid.toPlainString()
                + ". Outstanding: ₹" + outstanding.toPlainString()
                + ". Please contact the Brickworks accounts team and quote the invoice number for payment instructions.";
        try {
            PaymentReminderProviderResult result = provider.send(new PaymentReminderMessage(
                    request.channel(), invoice.getCustomer().getCustomerName(),
                    invoice.getInvoiceNumber(), destination, invoice.getInvoiceAmount(), paid, outstanding, message));
            if (!result.accepted()) {
                throw new IntegrationUnavailableException(request.channel() + " provider did not accept the reminder.");
            }
            record(customerId, invoice.getId(), request.channel(), "SENT", result);
        } catch (RuntimeException ex) {
            record(customerId, invoice.getId(), request.channel(), "FAILED", null);
            throw ex;
        }
    }

    public Map<PaymentReminderChannel, Boolean> availability() {
        return Map.of(
                PaymentReminderChannel.WHATSAPP,
                providers.stream().filter(provider -> provider.supports(PaymentReminderChannel.WHATSAPP))
                        .findFirst().map(PaymentReminderProvider::isConfigured).orElse(false),
                PaymentReminderChannel.SMS,
                providers.stream().filter(provider -> provider.supports(PaymentReminderChannel.SMS))
                        .findFirst().map(PaymentReminderProvider::isConfigured).orElse(false));
    }

    public List<PaymentReminderHistory> history(long customerId) {
        return history == null ? List.of() : history.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    private void record(long customerId, long invoiceId, PaymentReminderChannel channel,
                        String status, PaymentReminderProviderResult result) {
        if (history == null) return;
        history.save(new PaymentReminderHistory(customerId, invoiceId, channel, status,
                result == null ? null : result.providerReference(),
                result == null ? null : result.providerResponse()));
    }

    private IntegrationUnavailableException unavailable(PaymentReminderChannel channel) {
        return new IntegrationUnavailableException(
                channel + " reminders are unavailable because no configured provider is available.");
    }
}
