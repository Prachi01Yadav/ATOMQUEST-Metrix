package com.atomquest.portal.controller.v1;

import com.atomquest.portal.dto.checkin.CheckinCreateRequest;
import com.atomquest.portal.dto.checkin.CheckinResponse;
import com.atomquest.portal.dto.checkin.CheckinUpdateRequest;
import com.atomquest.portal.dto.checkin.ManagerCheckinCommentRequest;
import com.atomquest.portal.dto.checkin.QuarterWindowStatusResponse;
import com.atomquest.portal.model.enums.Quarter;
import com.atomquest.portal.security.SecurityUtils;
import com.atomquest.portal.service.CheckInService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/checkins")
@RequiredArgsConstructor
public class CheckInController {

    private final CheckInService checkInService;

    @GetMapping("/window")
    @PreAuthorize("hasAnyRole('EMPLOYEE','MANAGER','ADMIN')")
    public QuarterWindowStatusResponse window(
            @RequestParam("cycle_id") UUID cycleId,
            @RequestParam Quarter quarter,
            @RequestParam(value = "force_open", defaultValue = "false") boolean forceOpen
    ) {
        return checkInService.windowStatus(cycleId, quarter, forceOpen, SecurityUtils.getCurrentUser());
    }

    @GetMapping("/goal/{goalId}")
    @PreAuthorize("hasAnyRole('EMPLOYEE','MANAGER','ADMIN')")
    public List<CheckinResponse> listByGoal(@PathVariable UUID goalId) {
        return checkInService.listByGoal(goalId, SecurityUtils.getCurrentUser());
    }

    @PostMapping("/goal/{goalId}")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    public CheckinResponse create(@PathVariable UUID goalId, @Valid @RequestBody CheckinCreateRequest request) {
        return checkInService.createCheckin(goalId, request, SecurityUtils.getCurrentUser());
    }

    @PatchMapping("/{checkinId}")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public CheckinResponse update(@PathVariable UUID checkinId, @Valid @RequestBody CheckinUpdateRequest request) {
        return checkInService.updateCheckin(checkinId, request, SecurityUtils.getCurrentUser());
    }

    @PostMapping("/{checkinId}/manager-comment")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public CheckinResponse managerComment(
            @PathVariable UUID checkinId,
            @Valid @RequestBody ManagerCheckinCommentRequest request
    ) {
        return checkInService.addManagerComment(checkinId, request, SecurityUtils.getCurrentUser());
    }
}
