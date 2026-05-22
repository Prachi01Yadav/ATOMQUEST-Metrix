package com.atomquest.portal.model;

import com.atomquest.portal.model.enums.EscalationRuleType;
import com.atomquest.portal.model.enums.NotificationTarget;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "escalation_rules")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EscalationRule extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "rule_type", nullable = false, length = 64)
    private EscalationRuleType ruleType;

    @Column(name = "threshold_days", nullable = false)
    private int thresholdDays;

    @Column(name = "notification_target", nullable = false, length = 32)
    private NotificationTarget notificationTarget;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
