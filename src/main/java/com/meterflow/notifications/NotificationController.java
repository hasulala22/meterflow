package com.meterflow.notifications;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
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
    @ResponseStatus(HttpStatus.CREATED)
    public Map send(@Valid @RequestBody SendNotificationRequest req) {
        String eventType = (req.eventType() != null && !req.eventType().isBlank())
                ? req.eventType() : "GENERIC_EVENT";
        String payload = (req.payload() != null && !req.payload().isBlank())
                ? req.payload() : "{}";
        NotificationLog log = new NotificationLog(req.recipient(), eventType, payload);
        NotificationLog saved = repository.save(log);
        Map body = new LinkedHashMap();
        body.put("id", saved.getId());
        body.put("recipient", saved.getRecipient());
        body.put("eventType", saved.getEventType());
        body.put("payload", saved.getPayload());
        body.put("signatureHmacSha256", saved.getSignatureHmacSha256());
        body.put("deliveryAttempts", saved.getDeliveryAttempts());
        body.put("status", saved.getStatus());
        body.put("createdAt", saved.getCreatedAt());
        return body;
    }
    @PostMapping("/{id}/replay")
    public Map replay(@PathVariable Long id) {
        Optional found = repository.findById(id);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification log not found");
        }
        NotificationLog log = (NotificationLog) found.get();
        log.replay();
        NotificationLog saved = repository.save(log);
        Map body = new LinkedHashMap();
        body.put("id", saved.getId());
        body.put("recipient", saved.getRecipient());
        body.put("eventType", saved.getEventType());
        body.put("payload", saved.getPayload());
        body.put("signatureHmacSha256", saved.getSignatureHmacSha256());
        body.put("deliveryAttempts", saved.getDeliveryAttempts());
        body.put("status", saved.getStatus());
        return body;
    }
    @PostMapping("/webhook/verify")
    public Map verifyWebhook(
            @RequestHeader("X-MeterFlow-Signature") String signature,
            @RequestBody String payload) {
        String expected = NotificationLog.computeHmacSha256(payload, "meterflow-hmac-secret-key-2026");
        boolean valid = expected.equals(signature);
        Map body = new LinkedHashMap();
        if (!valid) {
            body.put("valid", false);
            body.put("error", "Invalid HMAC-SHA256 webhook signature");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid HMAC-SHA256 webhook signature");
        }
        body.put("valid", true);
        body.put("algorithm", "HmacSHA256");
        return body;
    }
}