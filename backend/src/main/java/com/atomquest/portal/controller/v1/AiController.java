package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.ai.ParseNlRequest;
import com.atomquest.portal.dto.ai.RiskAnalysisRequest;
import com.atomquest.portal.dto.ai.ScoreGoalRequest;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.service.AiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;
    private final GoalRepository goalRepository;

    @PostMapping("/score-goal")
    @PreAuthorize("hasAnyRole('EMPLOYEE','MANAGER','ADMIN')")
    public Map<String, Object> scoreGoal(@Valid @RequestBody ScoreGoalRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", request.title());
        payload.put("description", request.description());
        payload.put("uom_type", request.uomType().getValue());
        payload.put("target_value", request.targetValue());
        payload.put("target_date", request.targetDate() != null ? request.targetDate().toString() : null);
        return aiService.scoreGoal(payload);
    }

    @PostMapping("/parse-natural-language")
    @PreAuthorize("hasAnyRole('EMPLOYEE','MANAGER','ADMIN')")
    public Map<String, Object> parseNaturalLanguage(@Valid @RequestBody ParseNlRequest request) {
        return aiService.parseNaturalLanguage(request.text());
    }

    @PostMapping("/risk-analysis")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public List<Map<String, Object>> riskAnalysis(@Valid @RequestBody RiskAnalysisRequest request) {
        List<Goal> goals = goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(
                request.employeeId(), request.cycleId());
        List<Map<String, Object>> payload = goals.stream().map(g -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", g.getTitle());
            item.put("status", g.getStatus().getValue());
            item.put("weightage", g.getWeightage());
            return item;
        }).toList();
        return aiService.riskAnalysis(payload);
    }
}
