package com.atomquest.portal.service;

import com.atomquest.portal.dto.admin.UnlockGoalRequest;
import com.atomquest.portal.dto.goal.GoalCreateRequest;
import com.atomquest.portal.dto.goal.GoalValidationResponse;
import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.model.Cycle;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.UoMType;
import com.atomquest.portal.repository.AuditLogRepository;
import com.atomquest.portal.repository.CycleRepository;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class GoalServiceTest {

    @Autowired
    private GoalService goalService;

    @Autowired
    private ApprovalService approvalService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CycleRepository cycleRepository;

    @Autowired
    private GoalRepository goalRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private User employee;
    private User manager;
    private User admin;
    private Cycle cycle;

    @BeforeEach
    void setUp() {
        employee = userRepository.findByEmail("emp1@demo.com").orElseThrow();
        manager = userRepository.findByEmail("manager1@demo.com").orElseThrow();
        admin = userRepository.findByEmail("admin@demo.com").orElseThrow();

        cycle = cycleRepository.save(Cycle.builder()
                .name("FY2025-26-Test")
                .goalSettingOpen(LocalDate.of(2025, 5, 1))
                .q1Open(LocalDate.of(2025, 7, 1))
                .q2Open(LocalDate.of(2025, 10, 1))
                .q3Open(LocalDate.of(2026, 1, 1))
                .q4Open(LocalDate.of(2026, 4, 1))
                .active(true)
                .build());
    }

    @Test
    void validateGoalsForSubmissionRequiresExactTotalWeightage() {
        createGoal(employee, 50.0, "Goal A");
        createGoal(employee, 40.0, "Goal B");

        GoalValidationResponse result = goalService.validateGoalsForSubmission(employee.getId(), cycle.getId());

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).anyMatch(error -> error.field().equals("weightage"));
    }

    @Test
    void validateGoalsForSubmissionRequiresMinimumWeightPerGoal() {
        createGoal(employee, 5.0, "Too Light");
        createGoal(employee, 95.0, "Heavy");

        GoalValidationResponse result = goalService.validateGoalsForSubmission(employee.getId(), cycle.getId());

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).anyMatch(error -> error.field().contains("weightage"));
    }

    @Test
    void validateGoalsForSubmissionRejectsMoreThanEightGoals() {
        for (int i = 1; i <= 9; i++) {
            goalRepository.save(Goal.builder()
                    .employee(employee)
                    .cycle(cycle)
                    .thrustArea("Growth")
                    .title("Goal " + i)
                    .uomType(UoMType.NUMERIC_MIN)
                    .targetValue(100.0)
                    .weightage(11.11)
                    .status(GoalStatus.DRAFT)
                    .build());
        }

        GoalValidationResponse result = goalService.validateGoalsForSubmission(employee.getId(), cycle.getId());

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).anyMatch(error -> error.field().equals("goals")
                && error.message().contains("Maximum 8 goals"));
    }

    @Test
    void submitApproveUnlockFlowFollowsStateMachine() {
        Goal goalA = createGoal(employee, 50.0, "Goal A");
        Goal goalB = createGoal(employee, 50.0, "Goal B");

        goalService.submitAllGoals(employee, cycle.getId());

        Goal submittedA = goalRepository.findById(goalA.getId()).orElseThrow();
        assertThat(submittedA.getStatus()).isEqualTo(GoalStatus.SUBMITTED);

        Goal locked = approvalService.approveGoal(submittedA.getId(), manager);
        assertThat(locked.getStatus()).isEqualTo(GoalStatus.LOCKED);
        assertThat(locked.getLockedAt()).isNotNull();

        var unlock = approvalService.unlockGoal(
                locked.getId(), admin, new UnlockGoalRequest("Compliance review required"));
        assertThat(unlock.goal().status()).isEqualTo(GoalStatus.DRAFT);
        assertThat(auditLogRepository.countByGoal_IdAndChangeType(locked.getId(), "admin_unlock")).isEqualTo(1);

        Goal returned = approvalService.returnGoal(
                goalRepository.findById(goalB.getId()).orElseThrow().getId(),
                manager,
                new com.atomquest.portal.dto.approval.ReturnGoalRequest("Please revise targets"));
        assertThat(returned.getStatus()).isEqualTo(GoalStatus.DRAFT);
        assertThat(returned.getManagerReturnComment()).isEqualTo("Please revise targets");
    }

    @Test
    void submitFailsWhenValidationDoesNotPass() {
        createGoal(employee, 60.0, "Only one");

        assertThatThrownBy(() -> goalService.submitAllGoals(employee, cycle.getId()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus().value()).isEqualTo(400));
    }

    private Goal createGoal(User owner, double weightage, String title) {
        GoalCreateRequest request = new GoalCreateRequest(
                "Growth",
                title,
                "Description",
                UoMType.NUMERIC_MIN,
                100.0,
                null,
                weightage,
                cycle.getId());
        return goalService.createGoal(owner, request);
    }
}
