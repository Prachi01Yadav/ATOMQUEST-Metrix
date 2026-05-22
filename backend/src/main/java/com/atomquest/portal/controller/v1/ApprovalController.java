package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.approval.ApproveAllResponse;
import com.atomquest.portal.dto.approval.GoalInlineEditRequest;
import com.atomquest.portal.dto.approval.ReturnGoalRequest;
import com.atomquest.portal.dto.approval.TeamMemberSummary;
import com.atomquest.portal.dto.goal.GoalResponse;
import com.atomquest.portal.mapper.GoalMapper;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.security.SecurityUtils;
import com.atomquest.portal.service.ApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;

    @GetMapping("/team/summary")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public List<TeamMemberSummary> teamSummary(@RequestParam("cycle_id") UUID cycleId) {
        return approvalService.getTeamSummary(SecurityUtils.getCurrentUser(), cycleId);
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public List<GoalResponse> employeeGoals(
            @PathVariable UUID employeeId,
            @RequestParam("cycle_id") UUID cycleId,
            @RequestParam(value = "status", required = false) GoalStatus status
    ) {
        return approvalService.getEmployeeGoals(
                        SecurityUtils.getCurrentUser(), employeeId, cycleId, status)
                .stream()
                .map(GoalMapper::toResponse)
                .toList();
    }

    @PatchMapping("/{goalId}")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public GoalResponse inlineEdit(@PathVariable UUID goalId, @Valid @RequestBody GoalInlineEditRequest request) {
        return GoalMapper.toResponse(
                approvalService.inlineEditGoal(goalId, SecurityUtils.getCurrentUser(), request));
    }

    @PostMapping("/{goalId}/approve")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public GoalResponse approve(@PathVariable UUID goalId) {
        return GoalMapper.toResponse(approvalService.approveGoal(goalId, SecurityUtils.getCurrentUser()));
    }

    @PostMapping("/{goalId}/return")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public GoalResponse returnGoal(@PathVariable UUID goalId, @Valid @RequestBody ReturnGoalRequest request) {
        return GoalMapper.toResponse(
                approvalService.returnGoal(goalId, SecurityUtils.getCurrentUser(), request));
    }

    @PostMapping("/employee/{employeeId}/approve-all")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApproveAllResponse approveAll(
            @PathVariable UUID employeeId,
            @RequestParam("cycle_id") UUID cycleId
    ) {
        return approvalService.approveAllForEmployee(employeeId, cycleId, SecurityUtils.getCurrentUser());
    }
}
