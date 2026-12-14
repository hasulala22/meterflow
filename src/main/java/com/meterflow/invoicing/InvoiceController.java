package com.meterflow.invoicing;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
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
    public List<Invoice> listAll() {
        return repository.findAll();
    }
    @PostMapping("/billing-run")
    public ResponseEntity<?> billingRun(@RequestBody BillingRunRequest req) {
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
    public ResponseEntity<?> issue(@PathVariable Long id) {
        return repository.findById(id).map(inv -> {
            inv.issue();
            return ResponseEntity.ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/pay")
    public ResponseEntity<?> pay(@PathVariable Long id) {
        return repository.findById(id).map(inv -> {
            inv.markPaid();
            return ResponseEntity.ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/void")
    public ResponseEntity<?> voidInv(@PathVariable Long id) {
        return repository.findById(id).map(inv -> {
            inv.voidInvoice();
            return ResponseEntity.ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/credit-note")
    public ResponseEntity<?> creditNote(@PathVariable Long id, @RequestBody CreditNoteRequest req) {
        return repository.findById(id).map(inv -> {
            inv.creditNote(req.amount());
            return ResponseEntity.ok(repository.save(inv));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
