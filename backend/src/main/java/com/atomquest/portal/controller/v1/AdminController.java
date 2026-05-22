package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.admin.AuditLogResponse;
import com.atomquest.portal.dto.admin.LockedGoalSummary;
import com.atomquest.portal.dto.admin.UnlockGoalRequest;
import com.atomquest.portal.dto.admin.UnlockGoalResponse;
import com.atomquest.portal.security.SecurityUtils;
import com.atomquest.portal.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditLogResponse> auditLogs(@RequestParam(value = "limit", required = false) Integer limit) {
        return adminService.listAuditLogs(limit);
    }

    @GetMapping("/goals/locked")
    @PreAuthorize("hasRole('ADMIN')")
    public List<LockedGoalSummary> lockedGoals() {
        return adminService.listLockedGoals();
    }

    @PostMapping("/goals/{goalId}/unlock")
    @PreAuthorize("hasRole('ADMIN')")
    public UnlockGoalResponse unlock(@PathVariable UUID goalId, @Valid @RequestBody UnlockGoalRequest request) {
        return adminService.unlockGoal(goalId, SecurityUtils.getCurrentUser(), request);
    }
}
