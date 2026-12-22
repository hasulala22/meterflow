package com.meterflow.notifications;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    public record SendNotificationRequest(
            @NotBlank(message = "recipient is required") String recipient,
            String eventType,
            String payload
    ) {}

    private final NotificationLogRepository repository;
    private final String webhookSecret;

    public NotificationController(
            NotificationLogRepository repository,
            @Value("${meterflow.webhook.secret:meterflow-hmac-secret-key-2026}") String webhookSecret
    ) {
        this.repository = repository;
        this.webhookSecret = webhookSecret;
    }

    @GetMapping
    public Page<NotificationLog> listAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @PostMapping(value = "/send", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> send(@Valid @RequestBody SendNotificationRequest req) {
        String eventType = (req.eventType() != null && !req.eventType().isBlank())
                ? req.eventType() : "GENERIC_EVENT";
        String payload = (req.payload() != null && !req.payload().isBlank())
                ? req.payload() : "{}";

        NotificationLog log = new NotificationLog(req.recipient(), eventType, payload);
        NotificationLog saved = repository.save(log);

        Map<String, Object> body = new LinkedHashMap<>();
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

    @PostMapping(value = "/{id}/replay", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> replay(@PathVariable Long id) {
        Optional<NotificationLog> found = repository.findById(id);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification log not found");
        }
        NotificationLog log = found.get();
        log.replay();
        NotificationLog saved = repository.save(log);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", saved.getId());
        body.put("recipient", saved.getRecipient());
        body.put("eventType", saved.getEventType());
        body.put("payload", saved.getPayload());
        body.put("signatureHmacSha256", saved.getSignatureHmacSha256());
        body.put("deliveryAttempts", saved.getDeliveryAttempts());
        body.put("status", saved.getStatus());
        return body;
    }

    @PostMapping(value = "/webhook/verify", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> verifyWebhook(
            @RequestHeader("X-MeterFlow-Signature") String signature,
            @RequestBody String payload
    ) {
        String expected = NotificationLog.computeHmacSha256(payload, webhookSecret);
        if (!expected.equals(signature)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid HMAC-SHA256 webhook signature");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("valid", true);
        body.put("algorithm", "HmacSHA256");
        return body;
    }
}