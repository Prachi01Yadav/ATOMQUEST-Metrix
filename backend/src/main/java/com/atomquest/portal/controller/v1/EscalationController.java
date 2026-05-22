package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.escalation.EscalationLogResponse;
import com.atomquest.portal.dto.escalation.EscalationRuleRequest;
import com.atomquest.portal.dto.escalation.EscalationRuleResponse;
import com.atomquest.portal.dto.escalation.EscalationRunResponse;
import com.atomquest.portal.service.EscalationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/v1/escalations")
@RequiredArgsConstructor
public class EscalationController {

    private final EscalationService escalationService;

    @GetMapping("/rules")
    @PreAuthorize("hasRole('ADMIN')")
    public List<EscalationRuleResponse> listRules() {
        return escalationService.listRules();
    }

    @PostMapping("/rules")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EscalationRuleResponse createRule(@Valid @RequestBody EscalationRuleRequest request) {
        return escalationService.createRule(request);
    }

    @DeleteMapping("/rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteRule(@PathVariable UUID id) {
        escalationService.deleteRule(id);
    }

    @GetMapping("/logs")
    @PreAuthorize("hasRole('ADMIN')")
    public List<EscalationLogResponse> listLogs(@RequestParam(value = "limit", required = false) Integer limit) {
        return escalationService.listLogs(limit);
    }

    @PostMapping("/logs/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    public EscalationLogResponse resolve(@PathVariable UUID id) {
        return escalationService.resolveLog(id);
    }

    @PostMapping("/run")
    @PreAuthorize("hasRole('ADMIN')")
    public EscalationRunResponse run() {
        return escalationService.runAllEscalations();
    }
}
