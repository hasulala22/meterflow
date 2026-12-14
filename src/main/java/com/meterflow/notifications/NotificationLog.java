package com.meterflow.notifications;
import jakarta.persistence.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
@Entity
@Table(name = "notification_logs")
public class NotificationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String recipient;
    @Column(nullable = false)
    private String eventType;
    @Column(length = 4000)
    private String payload;
    @Column(nullable = false)
    private String signatureHmacSha256;
    @Column(nullable = false)
    private int deliveryAttempts = 1;
    @Column(nullable = false)
    private String status = "DELIVERED";
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
    public NotificationLog() {}
    public NotificationLog(String recipient, String eventType, String payload) {
        this.recipient = recipient;
        this.eventType = eventType;
        this.payload = payload;
        this.signatureHmacSha256 = computeHmacSha256(payload, "meterflow-hmac-secret-key-2026");
        this.deliveryAttempts = 1;
        this.status = "DELIVERED";
        this.createdAt = Instant.now();
    }
    public void replay() {
        this.deliveryAttempts++;
        this.signatureHmacSha256 = computeHmacSha256(this.payload, "meterflow-hmac-secret-key-2026");
        this.status = "REPLAYED_DELIVERED";
    }
    public static String computeHmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] rawHmac = mac.doFinal((data != null ? data : "").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(rawHmac);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256", e);
        }
    }
    public Long getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getEventType() { return eventType; }
    public String getPayload() { return payload; }
    public String getSignatureHmacSha256() { return signatureHmacSha256; }
    public int getDeliveryAttempts() { return deliveryAttempts; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}