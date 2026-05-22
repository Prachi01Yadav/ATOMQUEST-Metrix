package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.cycle.CycleCreateRequest;
import com.atomquest.portal.dto.cycle.CycleResponse;
import com.atomquest.portal.dto.cycle.CycleUpdateRequest;
import com.atomquest.portal.service.CycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cycles")
@RequiredArgsConstructor
public class CycleController {

    private final CycleService cycleService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public List<CycleResponse> list() {
        return cycleService.listCycles();
    }

    @GetMapping("/active")
    @PreAuthorize("isAuthenticated()")
    public CycleResponse active() {
        return cycleService.getActiveCycle();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CycleResponse create(@Valid @RequestBody CycleCreateRequest request) {
        return cycleService.createCycle(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CycleResponse update(@PathVariable UUID id, @Valid @RequestBody CycleUpdateRequest request) {
        return cycleService.updateCycle(id, request);
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public CycleResponse activate(@PathVariable UUID id) {
        return cycleService.activateCycle(id);
    }
}
