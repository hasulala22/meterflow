package com.meterflow.payments;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;

    public PaymentController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @GetMapping
    public List<Payment> listAll() {
        return paymentRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createPayment(@RequestBody Payment payment) {
        if (paymentRepository.existsByIdempotencyKey(payment.getIdempotencyKey())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Duplicate payment ignored", "idempotencyKey", payment.getIdempotencyKey()));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentRepository.save(payment));
    }

    @PostMapping("/{id}/succeed")
    public ResponseEntity<Payment> succeed(@PathVariable Long id) {
        return paymentRepository.findById(id)
                .map(p -> {
                    p.markSucceeded();
                    return ResponseEntity.ok(paymentRepository.save(p));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/fail")
    public ResponseEntity<Payment> fail(@PathVariable Long id) {
        return paymentRepository.findById(id)
                .map(p -> {
                    p.markFailed();
                    return ResponseEntity.ok(paymentRepository.save(p));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<Payment> refund(@PathVariable Long id) {
        return paymentRepository.findById(id)
                .map(p -> {
                    p.refund();
                    return ResponseEntity.ok(paymentRepository.save(p));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}