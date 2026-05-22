package com.atomquest.portal.controller.v1;

import com.atomquest.portal.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/qoq-trends")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> qoqTrends() {
        return analyticsService.qoqTrends();
    }

    @GetMapping("/goal-distribution")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public Map<String, Object> goalDistribution(@RequestParam("cycle_id") UUID cycleId) {
        return analyticsService.goalDistribution(cycleId);
    }

    @GetMapping("/completion-heatmap")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public Map<String, Object> completionHeatmap(@RequestParam("cycle_id") UUID cycleId) {
        return analyticsService.completionHeatmap(cycleId);
    }

    @GetMapping("/manager-effectiveness")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public Map<String, Object> managerEffectiveness(@RequestParam("cycle_id") UUID cycleId) {
        return analyticsService.managerEffectiveness(cycleId);
    }
}
