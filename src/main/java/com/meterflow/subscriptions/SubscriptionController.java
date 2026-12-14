package com.meterflow.subscriptions;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

    private final SubscriptionRepository repository;

    public SubscriptionController(SubscriptionRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Subscription> listAll() {
        return repository.findAll();
    }

    @PostMapping
    public Subscription create(@RequestBody Map<String, Object> req) {
        Subscription sub = new Subscription(
                req.get("customerId").toString(),
                Long.valueOf(req.get("planId").toString())
        );
        if (req.containsKey("seats")) {
            sub.setSeats(Integer.parseInt(req.get("seats").toString()));
        }
        if (req.containsKey("monthlyBudget")) {
            sub.setMonthlyBudget(new BigDecimal(req.get("monthlyBudget").toString()));
        }
        return repository.save(sub);
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<?> activate(@PathVariable Long id) {
        return repository.findById(id).map(sub -> {
            sub.activate();
            return ResponseEntity.ok(repository.save(sub));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<?> pause(@PathVariable Long id) {
        return repository.findById(id).map(sub -> {
            sub.pause();
            return ResponseEntity.ok(repository.save(sub));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable Long id) {
        return repository.findById(id).map(sub -> {
            sub.cancel();
            return ResponseEntity.ok(repository.save(sub));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/change-plan")
    public ResponseEntity<?> changePlan(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        return repository.findById(id).map(sub -> {
            Long newPlanId = Long.valueOf(req.get("newPlanId").toString());
            BigDecimal oldRate = new BigDecimal(req.get("oldPlanRate").toString());
            BigDecimal newRate = new BigDecimal(req.get("newPlanRate").toString());
            BigDecimal netProration = sub.changePlanWithProration(newPlanId, oldRate, newRate);
            repository.save(sub);
            return ResponseEntity.ok(Map.of(
                    "subscriptionId", sub.getId(),
                    "newPlanId", sub.getPlanId(),
                    "netProrationAdjustment", netProration,
                    "accumulatedCredit", sub.getProrationCredit()
            ));
        }).orElse(ResponseEntity.notFound().build());
    }
}