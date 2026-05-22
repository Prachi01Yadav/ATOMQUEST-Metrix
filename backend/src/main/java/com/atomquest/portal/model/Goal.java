package com.atomquest.portal.model;

import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.UoMType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "goals",
        indexes = @Index(name = "ix_goals_employee_cycle", columnList = "employee_id, cycle_id")
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Goal extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cycle_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Cycle cycle;

    @Column(name = "thrust_area", nullable = false, length = 128)
    private String thrustArea;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "uom_type", nullable = false, length = 32)
    private UoMType uomType;

    @Column(name = "target_value")
    private Double targetValue;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(nullable = false)
    private Double weightage;

    @Column(nullable = false, length = 32)
    @Builder.Default
    private GoalStatus status = GoalStatus.DRAFT;

    @Column(name = "is_shared", nullable = false)
    @Builder.Default
    private boolean shared = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shared_by")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User sharedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "primary_shared_goal_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Goal primarySharedGoal;

    /** Polygon transaction hash after SHA-256 goal-state anchoring. */
    @Column(name = "blockchain_tx_hash", length = 128)
    private String blockchainTxHash;

    @Column(name = "blockchain_verified", nullable = false)
    @Builder.Default
    private boolean blockchainVerified = false;

    @Column(name = "manager_return_comment", columnDefinition = "TEXT")
    private String managerReturnComment;

    @Column(name = "locked_at")
    private Instant lockedAt;

    @OneToMany(mappedBy = "goal", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<CheckIn> checkIns = new ArrayList<>();

    @OneToMany(mappedBy = "goal", fetch = FetchType.LAZY)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<AuditLog> auditLogs = new ArrayList<>();

    public void addCheckIn(CheckIn checkIn) {
        checkIns.add(checkIn);
        checkIn.setGoal(this);
    }

    public void removeCheckIn(CheckIn checkIn) {
        checkIns.remove(checkIn);
        checkIn.setGoal(null);
    }
}
