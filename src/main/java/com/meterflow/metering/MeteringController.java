package com.meterflow.metering;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/usage")
public class MeteringController {

    private final UsageEventRepository usageEventRepository;

    public MeteringController(UsageEventRepository usageEventRepository) {
        this.usageEventRepository = usageEventRepository;
    }

    @PostMapping
    public ResponseEntity<?> ingestEvent(@RequestBody UsageEvent event) {
        if (usageEventRepository.existsByIdempotencyKey(event.getIdempotencyKey())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Duplicate event ignored", "idempotencyKey", event.getIdempotencyKey()));
        }
        UsageEvent saved = usageEventRepository.save(event);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/subscription/{subscriptionId}/total")
    public Map<String, Object> getTotalUsage(@PathVariable Long subscriptionId) {
        long total = usageEventRepository.sumQuantityBySubscriptionId(subscriptionId);
        return Map.of("subscriptionId", subscriptionId, "totalQuantity", total);
    }
}