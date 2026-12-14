package com.meterflow.metering;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/usage")
public class MeteringController {

    public record EventPayload(
            String idempotencyKey,
            Long subscriptionId,
            String metricName,
            long quantity,
            String distinctKey,
            String eventTimestamp
    ) {}

    private final UsageEventRepository repository;
    private final Map<String, Object> liveSpendCache = new ConcurrentHashMap<>();

    public MeteringController(UsageEventRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<?> ingest(@RequestBody EventPayload req) {
        if (repository.existsByIdempotencyKey(req.idempotencyKey())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Duplicate idempotencyKey ignored", "idempotencyKey", req.idempotencyKey()));
        }
        try {
            UsageEvent event = toEntity(req);
            liveSpendCache.clear();
            return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(event));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/batch")
    public ResponseEntity<?> ingestBatch(@RequestBody List<EventPayload> events) {
        if (events.size() > 1000) {
            return ResponseEntity.badRequest().body(Map.of("error", "Batch limit is 1,000 events per request"));
        }
        int accepted = 0;
        int duplicatesIgnored = 0;
        int lateAdjustments = 0;
        List<UsageEvent> toSave = new ArrayList<>();
        Set<String> seenInBatch = new HashSet<>();

        for (EventPayload req : events) {
            if (!seenInBatch.add(req.idempotencyKey()) || repository.existsByIdempotencyKey(req.idempotencyKey())) {
                duplicatesIgnored++;
                continue;
            }
            UsageEvent event = toEntity(req);
            if (event.isLateAdjustment()) {
                lateAdjustments++;
            }
            toSave.add(event);
            accepted++;
        }
        repository.saveAll(toSave);
        liveSpendCache.clear();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "accepted", accepted,
                "duplicatesIgnored", duplicatesIgnored,
                "lateAdjustments", lateAdjustments
        ));
    }

    @GetMapping("/subscription/{subscriptionId}/total")
    public Map<String, Object> totalUsage(
            @PathVariable Long subscriptionId,
            @RequestParam(defaultValue = "SUM") String aggregation) {
        long value = switch (aggregation.toUpperCase()) {
            case "COUNT" -> repository.countEventsBySubscriptionId(subscriptionId);
            case "MAX" -> repository.maxQuantityBySubscriptionId(subscriptionId);
            case "UNIQUE" -> repository.countDistinctBySubscriptionId(subscriptionId);
            case "LATEST" -> repository.findTopBySubscriptionIdOrderByEventTimestampDesc(subscriptionId)
                    .map(UsageEvent::getQuantity).orElse(0L);
            default -> repository.sumQuantityBySubscriptionId(subscriptionId);
        };
        return Map.of(
                "subscriptionId", subscriptionId,
                "aggregation", aggregation.toUpperCase(),
                "totalQuantity", value
        );
    }

    @GetMapping("/subscription/{subscriptionId}/live-spend")
    @SuppressWarnings("unchecked")
    public Map<String, Object> liveSpend(
            @PathVariable Long subscriptionId,
            @RequestParam(defaultValue = "2.50") BigDecimal unitPrice,
            @RequestParam(defaultValue = "5000.00") BigDecimal budget) {
        String cacheKey = subscriptionId + "-" + unitPrice + "-" + budget;
        return (Map<String, Object>) liveSpendCache.computeIfAbsent(cacheKey, k -> {
            long totalUnits = repository.sumQuantityBySubscriptionId(subscriptionId);
            BigDecimal estimatedSpend = unitPrice.multiply(BigDecimal.valueOf(totalUnits))
                    .setScale(4, RoundingMode.HALF_UP);

            double percentUsed = budget.compareTo(BigDecimal.ZERO) > 0
                    ? estimatedSpend.divide(budget, 4, RoundingMode.HALF_UP).doubleValue() * 100.0
                    : 0.0;

            String alertLevel = "NONE";
            if (percentUsed >= 100.0) alertLevel = "ALERT_100_BUDGET_EXCEEDED";
            else if (percentUsed >= 80.0) alertLevel = "ALERT_80_WARNING";
            else if (percentUsed >= 50.0) alertLevel = "ALERT_50_NOTICE";

            return Map.of(
                    "subscriptionId", subscriptionId,
                    "totalUnits", totalUnits,
                    "estimatedSpend", estimatedSpend,
                    "budget", budget,
                    "budgetUtilizationPercent", Math.round(percentUsed * 100.0) / 100.0,
                    "budgetAlert", alertLevel,
                    "cachedAt", Instant.now().toString()
            );
        });
    }

    private UsageEvent toEntity(EventPayload req) {
        Instant eventTs = (req.eventTimestamp() != null && !req.eventTimestamp().isBlank())
                ? Instant.parse(req.eventTimestamp())
                : Instant.now();
        return new UsageEvent(
                req.idempotencyKey(),
                req.subscriptionId(),
                req.metricName(),
                req.quantity(),
                req.distinctKey(),
                eventTs
        );
    }
}
