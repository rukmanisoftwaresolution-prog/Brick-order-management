package com.brickworks.notification;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentReminderHistoryRepository extends JpaRepository<PaymentReminderHistory, Long> {
    List<PaymentReminderHistory> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
