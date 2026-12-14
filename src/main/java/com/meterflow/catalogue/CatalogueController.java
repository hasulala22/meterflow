package com.meterflow.catalogue;

import com.meterflow.shared.Money;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/plans")
public class CatalogueController {

    private final PlanRepository planRepository;
    private final PricingEngine pricingEngine;

    public CatalogueController(PlanRepository planRepository, PricingEngine pricingEngine) {
        this.planRepository = planRepository;
        this.pricingEngine = pricingEngine;
    }

    @GetMapping
    public List<Plan> listPlans() {
        return planRepository.findAll();
    }

    @PostMapping
    public Plan createPlan(@RequestBody Plan plan) {
        int nextVersion = planRepository.findTopByCodeOrderByVersionDesc(plan.getCode())
                .map(existing -> existing.getVersion() + 1)
                .orElse(1);
        plan.setVersion(nextVersion);
        return planRepository.save(plan);
    }

    @GetMapping("/{id}/simulate")
    public ResponseEntity<?> simulate(@PathVariable Long id, @RequestParam long usage) {
        return planRepository.findById(id)
                .map(plan -> {
                    Money total = pricingEngine.rateUsage(plan, usage);
                    return ResponseEntity.ok(Map.of(
                            "planCode", plan.getCode(),
                            "version", plan.getVersion(),
                            "usage", usage,
                            "estimatedAmount", total.getAmount(),
                            "currency", total.getCurrency()
                    ));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}