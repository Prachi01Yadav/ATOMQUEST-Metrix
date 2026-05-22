package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.goal.GoalCreateRequest;
import com.atomquest.portal.dto.goal.GoalResponse;
import com.atomquest.portal.dto.goal.GoalSubmitResponse;
import com.atomquest.portal.dto.goal.GoalUpdateRequest;
import com.atomquest.portal.dto.goal.GoalValidationResponse;
import com.atomquest.portal.mapper.GoalMapper;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.security.SecurityUtils;
import com.atomquest.portal.service.GoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE','MANAGER','ADMIN')")
    public List<GoalResponse> listGoals(
            @RequestParam("cycle_id") UUID cycleId,
            @RequestParam(value = "employee_id", required = false) UUID employeeId
    ) {
        return goalService.listGoals(SecurityUtils.getCurrentUser(), cycleId, employeeId).stream()
                .map(GoalMapper::toResponse)
                .toList();
    }

    @GetMapping("/validate")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public GoalValidationResponse validate(@RequestParam("cycle_id") UUID cycleId) {
        var user = SecurityUtils.getCurrentUser();
        return goalService.validateGoalsForSubmission(user.getId(), cycleId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    public GoalResponse create(@Valid @RequestBody GoalCreateRequest request) {
        Goal goal = goalService.createGoal(SecurityUtils.getCurrentUser(), request);
        return GoalMapper.toResponse(goal);
    }

    @PatchMapping("/{goalId}")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public GoalResponse update(@PathVariable UUID goalId, @Valid @RequestBody GoalUpdateRequest request) {
        Goal goal = goalService.updateGoal(SecurityUtils.getCurrentUser(), goalId, request);
        return GoalMapper.toResponse(goal);
    }

    @DeleteMapping("/{goalId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('EMPLOYEE')")
    public void delete(@PathVariable UUID goalId) {
        goalService.deleteGoal(SecurityUtils.getCurrentUser(), goalId);
    }

    @PostMapping("/submit")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public GoalSubmitResponse submit(@RequestParam("cycle_id") UUID cycleId) {
        return goalService.submitAllGoals(SecurityUtils.getCurrentUser(), cycleId);
    }
}
