package com.meterflow.payments;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    public record CreatePaymentRequest(String idempotencyKey, Long invoiceId, BigDecimal amount) {}
    public record FailPaymentRequest(String reason) {}
    public record RetryPaymentRequest(boolean forceSuccess) {}
    private final PaymentRepository repository;
    public PaymentController(PaymentRepository repository) {
        this.repository = repository;
    }
    @GetMapping
    public List<Payment> listAll() {
        return repository.findAll();
    }
    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreatePaymentRequest req) {
        if (repository.existsByIdempotencyKey(req.idempotencyKey())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Duplicate payment idempotencyKey", "idempotencyKey", req.idempotencyKey()));
        }
        Payment payment = new Payment(req.idempotencyKey(), req.invoiceId(), req.amount());
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(payment));
    }
    @PostMapping("/{id}/succeed")
    public ResponseEntity<?> succeed(@PathVariable Long id) {
        return repository.findById(id).map(p -> {
            p.succeed();
            return ResponseEntity.ok(repository.save(p));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/fail")
    public ResponseEntity<?> fail(@PathVariable Long id, @RequestBody(required = false) FailPaymentRequest req) {
        return repository.findById(id).map(p -> {
            String reason = (req != null && req.reason() != null) ? req.reason() : "Payment declined";
            p.fail(reason);
            return ResponseEntity.ok(repository.save(p));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/retry")
    public ResponseEntity<?> retry(@PathVariable Long id, @RequestBody(required = false) RetryPaymentRequest req) {
        return repository.findById(id).map(p -> {
            boolean forceSuccess = req != null && req.forceSuccess();
            try {
                boolean succeeded = p.attemptDunningRetry(forceSuccess);
                Payment saved = repository.save(p);
                return ResponseEntity.ok(Map.of(
                        "paymentId", saved.getId(),
                        "status", saved.getStatus(),
                        "retrySucceeded", succeeded,
                        "retryCount", saved.getRetryCount(),
                        "nextRetryAt", saved.getNextRetryAt() != null ? saved.getNextRetryAt().toString() : "NONE"
                ));
            } catch (IllegalStateException ex) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
            }
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
    @PostMapping("/{id}/refund")
    public ResponseEntity<?> refund(@PathVariable Long id) {
        return repository.findById(id).map(p -> {
            try {
                p.refund();
                return ResponseEntity.ok(repository.save(p));
            } catch (IllegalStateException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
            }
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
