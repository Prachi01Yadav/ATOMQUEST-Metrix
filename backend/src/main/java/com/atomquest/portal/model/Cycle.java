package com.atomquest.portal.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "performance_cycles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cycle extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 64)
    private String name;

    /** First day employees may create or edit goals for this cycle. */
    @Column(name = "goal_setting_open", nullable = false)
    private LocalDate goalSettingOpen;

    /** Quarter check-in window open dates (inclusive start of each quarter window). */
    @Column(name = "q1_open", nullable = false)
    private LocalDate q1Open;

    @Column(name = "q2_open", nullable = false)
    private LocalDate q2Open;

    @Column(name = "q3_open", nullable = false)
    private LocalDate q3Open;

    @Column(name = "q4_open", nullable = false)
    private LocalDate q4Open;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = false;

    @OneToMany(mappedBy = "cycle", fetch = FetchType.LAZY)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Goal> goals = new ArrayList<>();
}
