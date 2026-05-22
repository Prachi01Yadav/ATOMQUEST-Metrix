package com.atomquest.portal.model;

import com.atomquest.portal.model.enums.CheckinGoalStatus;
import com.atomquest.portal.model.enums.Quarter;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "quarterly_checkins",
        indexes = @Index(name = "ix_checkins_goal_quarter", columnList = "goal_id, quarter")
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CheckIn extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Goal goal;

    @Column(nullable = false, length = 8)
    private Quarter quarter;

    /** Actual numeric outcome for numeric UoM goals. */
    @Column(name = "actual_value")
    private Double actualValue;

    /** Actual completion date for timeline UoM goals. */
    @Column(name = "completion_date")
    private LocalDate completionDate;

    @Column(name = "goal_status", nullable = false, length = 32)
    @Builder.Default
    private CheckinGoalStatus goalStatus = CheckinGoalStatus.NOT_STARTED;

    @Column(name = "employee_notes", columnDefinition = "TEXT")
    private String employeeNotes;

    @Column(name = "manager_comment", columnDefinition = "TEXT")
    private String managerComment;

    /** Tracking-only score computed from UoM formula (mirrors goal_service.compute_checkin_score). */
    @Column(name = "computed_score")
    private Double computedScore;
}
