package com.meterflow.invoicing;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {
    public record BillingRunRequest(
            String billingRunKey,
            Long subscriptionId,
            BigDecimal subtotal,
            BigDecimal creditApplied,
            BigDecimal vatRate,
            String currency,
            String lineItemSummary
    ) {}
    public record CreditNoteRequest(BigDecimal amount) {}
    private final InvoiceRepository repository;
    public InvoiceController(InvoiceRepository repository) {
        this.repository = repository;
    }
    @GetMapping
    public Object listAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
    @PostMapping("/billing-run")
    public ResponseEntity<Object> billingRun(@RequestBody BillingRunRequest req) {
        var existingOpt = repository.findByBillingRunKey(req.billingRunKey());
        if (existingOpt.isPresent()) {
            Invoice existing = existingOpt.get();
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Idempotent billing run already executed", "invoiceId", existing.getId()));
        }
        Invoice invoice = Invoice.builder()
                .billingRunKey(req.billingRunKey())
                .subscriptionId(req.subscriptionId())
                .subtotal(req.subtotal() != null ? req.subtotal() : BigDecimal.ZERO)
                .creditApplied(req.creditApplied() != null ? req.creditApplied() : BigDecimal.ZERO)
                .vatRate(req.vatRate() != null ? req.vatRate() : new BigDecimal("0.15"))
                .currency(req.currency() != null ? req.currency() : "BDT")
                .lineItemSummary(req.lineItemSummary() != null ? req.lineItemSummary() : "Usage charges")
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(invoice));
    }
    @PostMapping("/{id}/issue")
    public ResponseEntity<Object> issue(@PathVariable Long id) {
        return repository.findById(id).map(inv -> {
            inv.issue();
            return ResponseEntity.<Object>ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/pay")
    public ResponseEntity<Object> pay(@PathVariable Long id) {
        return repository.findById(id).map(inv -> {
            inv.markPaid();
            return ResponseEntity.<Object>ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/void")
    public ResponseEntity<Object> voidInv(@PathVariable Long id) {
        return repository.findById(id).map(inv -> {
            inv.voidInvoice();
            return ResponseEntity.<Object>ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/credit-note")
    public ResponseEntity<Object> creditNote(@PathVariable Long id, @RequestBody CreditNoteRequest req) {
        return repository.findById(id).map(inv -> {
            inv.creditNote(req.amount());
            return ResponseEntity.<Object>ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
}