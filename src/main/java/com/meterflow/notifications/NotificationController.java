package com.meterflow.notifications;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    public record SendNotificationRequest(
            @NotBlank(message = "recipient is required") String recipient,
            String eventType,
            String payload
    ) {}
    private final NotificationLogRepository repository;
    public NotificationController(NotificationLogRepository repository) {
        this.repository = repository;
    }
    @GetMapping
    public Object listAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
    @PostMapping("/send")
    public ResponseEntity<NotificationLog> send(@Valid @RequestBody SendNotificationRequest req) {
        String eventType = (req.eventType() != null && !req.eventType().isBlank())
                ? req.eventType() : "GENERIC_EVENT";
        String payload = (req.payload() != null && !req.payload().isBlank())
                ? req.payload() : "{}";
        NotificationLog log = new NotificationLog(req.recipient(), eventType, payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(log));
    }
    @PostMapping("/{id}/replay")
    public ResponseEntity<?> replay(@PathVariable Long id) {
        var found = repository.findById(id);
        if (found.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        NotificationLog log = found.get();
        log.replay();
        NotificationLog saved = repository.save(log);
        return ResponseEntity.status(HttpStatus.OK).body(saved);
    }
    @PostMapping("/webhook/verify")
    public ResponseEntity> verifyWebhook(
            @RequestHeader("X-MeterFlow-Signature") String signature,
            @RequestBody String payload) {
        String expected = NotificationLog.computeHmacSha256(payload, "meterflow-hmac-secret-key-2026");
        boolean valid = expected.equals(signature);
        if (!valid) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("valid", false, "error", "Invalid HMAC-SHA256 webhook signature"));
        }
        return ResponseEntity.status(HttpStatus.OK).body(Map.of("valid", true, "algorithm", "HmacSHA256"));
    }
}