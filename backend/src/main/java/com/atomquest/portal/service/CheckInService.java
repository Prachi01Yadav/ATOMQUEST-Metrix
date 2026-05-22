package com.atomquest.portal.service;

import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.dto.checkin.CheckinCreateRequest;
import com.atomquest.portal.dto.checkin.CheckinResponse;
import com.atomquest.portal.dto.checkin.CheckinUpdateRequest;
import com.atomquest.portal.dto.checkin.ManagerCheckinCommentRequest;
import com.atomquest.portal.dto.checkin.QuarterWindowStatusResponse;
import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.mapper.CheckinMapper;
import com.atomquest.portal.model.CheckIn;
import com.atomquest.portal.model.Cycle;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.Quarter;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.repository.CheckInRepository;
import com.atomquest.portal.repository.CycleRepository;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CheckInService {

    private final CheckInRepository checkInRepository;
    private final GoalRepository goalRepository;
    private final CycleRepository cycleRepository;
    private final UserRepository userRepository;
    private final WebSocketNotificationService webSocketNotificationService;
    private final NotificationService notificationService;
    private final AtomQuestProperties properties;

    @Transactional(readOnly = true)
    public List<CheckinResponse> listByGoal(UUID goalId, User currentUser) {
        Goal goal = loadGoal(goalId);
        authorizeGoalAccess(currentUser, goal);
        return checkInRepository.findByGoal_IdOrderByQuarterAsc(goalId).stream()
                .map(CheckinMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public QuarterWindowStatusResponse windowStatus(
            UUID cycleId,
            Quarter quarter,
            boolean forceOpen,
            User currentUser
    ) {
        if (currentUser.getRole() != Role.ADMIN) {
            forceOpen = false;
        }
        Cycle cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        boolean open = CycleService.isQuarterWindowOpen(cycle, quarter, today, forceOpen);
        String message = open
                ? "%s check-in window is open".formatted(quarter.getValue())
                : "%s check-in window is not open yet".formatted(quarter.getValue());
        return new QuarterWindowStatusResponse(
                quarter,
                open,
                message,
                CycleService.daysUntilOpen(cycle, quarter, today));
    }

    public CheckinResponse createCheckin(UUID goalId, CheckinCreateRequest request, User currentUser) {
        Goal goal = loadGoal(goalId);
        if (!goal.getEmployee().getId().equals(currentUser.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your goal");
        }
        if (goal.getStatus() != GoalStatus.LOCKED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Check-ins only on locked goals");
        }
        ensureWindowOpen(goal.getCycle(), request.quarter(), false, currentUser);

        if (checkInRepository.findByGoal_IdAndQuarter(goalId, request.quarter()).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Check-in already exists for this quarter");
        }

        double score = GoalService.computeCheckinScore(
                goal.getUomType(),
                goal.getTargetValue(),
                goal.getTargetDate(),
                request.actualValue(),
                request.completionDate(),
                LocalDate.now(ZoneOffset.UTC));

        CheckIn checkIn = CheckIn.builder()
                .goal(goal)
                .quarter(request.quarter())
                .actualValue(request.actualValue())
                .completionDate(request.completionDate())
                .goalStatus(request.goalStatus())
                .employeeNotes(request.employeeNotes())
                .computedScore(GoalService.capScoreForDisplay(score))
                .build();
        goal.addCheckIn(checkIn);
        CheckIn saved = checkInRepository.save(checkIn);

        webSocketNotificationService.notifyCheckinLogged(goal, currentUser, request.quarter().getValue());
        return CheckinMapper.toResponse(saved);
    }

    public CheckinResponse updateCheckin(UUID checkinId, CheckinUpdateRequest request, User currentUser) {
        CheckIn checkIn = checkInRepository.findById(checkinId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Check-in not found"));
        Goal goal = checkIn.getGoal();
        if (!goal.getEmployee().getId().equals(currentUser.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your check-in");
        }
        ensureWindowOpen(goal.getCycle(), checkIn.getQuarter(), false, currentUser);

        if (request.actualValue() != null) {
            checkIn.setActualValue(request.actualValue());
        }
        if (request.completionDate() != null) {
            checkIn.setCompletionDate(request.completionDate());
        }
        if (request.goalStatus() != null) {
            checkIn.setGoalStatus(request.goalStatus());
        }
        if (request.employeeNotes() != null) {
            checkIn.setEmployeeNotes(request.employeeNotes());
        }

        double score = GoalService.computeCheckinScore(
                goal.getUomType(),
                goal.getTargetValue(),
                goal.getTargetDate(),
                checkIn.getActualValue(),
                checkIn.getCompletionDate(),
                LocalDate.now(ZoneOffset.UTC));
        checkIn.setComputedScore(GoalService.capScoreForDisplay(score));

        return CheckinMapper.toResponse(checkInRepository.save(checkIn));
    }

    public CheckinResponse addManagerComment(UUID checkinId, ManagerCheckinCommentRequest request, User manager) {
        CheckIn checkIn = checkInRepository.findById(checkinId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Check-in not found"));
        Goal goal = checkIn.getGoal();
        User employee = goal.getEmployee();
        if (manager.getRole() == Role.MANAGER
                && (employee.getManager() == null || !employee.getManager().getId().equals(manager.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not a direct report");
        }
        if (manager.getRole() == Role.EMPLOYEE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Manager access required");
        }
        checkIn.setManagerComment(request.managerComment());
        return CheckinMapper.toResponse(checkInRepository.save(checkIn));
    }

    private void ensureWindowOpen(Cycle cycle, Quarter quarter, boolean forceOpen, User currentUser) {
        boolean adminForce = forceOpen && currentUser.getRole() == Role.ADMIN;
        if (!CycleService.isQuarterWindowOpen(cycle, quarter, LocalDate.now(ZoneOffset.UTC), adminForce)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Check-in window is closed for " + quarter.getValue());
        }
    }

    private Goal loadGoal(UUID goalId) {
        return goalRepository.findById(goalId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));
    }

    private void authorizeGoalAccess(User currentUser, Goal goal) {
        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }
        if (goal.getEmployee().getId().equals(currentUser.getId())) {
            return;
        }
        if (currentUser.getRole() == Role.MANAGER) {
            User employee = goal.getEmployee();
            if (employee.getManager() != null && employee.getManager().getId().equals(currentUser.getId())) {
                return;
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
    }

    @SuppressWarnings("unused")
    private String deepLink(String path) {
        String base = properties.getAppBaseUrl();
        if (base.endsWith("/")) {
            return base.substring(0, base.length() - 1) + path;
        }
        return base + path;
    }
}
