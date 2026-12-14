package com.meterflow.invoicing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByBillingRunKey(String billingRunKey);
    List<Invoice> findBySubscriptionId(Long subscriptionId);
}