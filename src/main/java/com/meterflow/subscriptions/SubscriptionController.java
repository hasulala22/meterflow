package com.meterflow.subscriptions;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

    private final SubscriptionRepository subscriptionRepository;

    public SubscriptionController(SubscriptionRepository subscriptionRepository) {
        this.subscriptionRepository = subscriptionRepository;
    }

    @GetMapping
    public List<Subscription> listAll() {
        return subscriptionRepository.findAll();
    }

    @PostMapping
    public Subscription create(@RequestBody Subscription subscription) {
        return subscriptionRepository.save(subscription);
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<Subscription> activate(@PathVariable Long id) {
        return subscriptionRepository.findById(id)
                .map(sub -> {
                    sub.activate();
                    return ResponseEntity.ok(subscriptionRepository.save(sub));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<Subscription> pause(@PathVariable Long id) {
        return subscriptionRepository.findById(id)
                .map(sub -> {
                    sub.pause();
                    return ResponseEntity.ok(subscriptionRepository.save(sub));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Subscription> cancel(@PathVariable Long id) {
        return subscriptionRepository.findById(id)
                .map(sub -> {
                    sub.cancel();
                    return ResponseEntity.ok(subscriptionRepository.save(sub));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}