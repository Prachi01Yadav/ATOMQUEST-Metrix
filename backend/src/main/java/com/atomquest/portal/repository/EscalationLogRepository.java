package com.atomquest.portal.repository;

import com.atomquest.portal.model.EscalationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EscalationLogRepository extends JpaRepository<EscalationLog, UUID> {

    List<EscalationLog> findAllByOrderBySentAtDesc();

    List<EscalationLog> findTop5ByOrderBySentAtDesc();

    boolean existsByRule_IdAndTargetUser_IdAndResolvedAtIsNull(UUID ruleId, UUID targetUserId);
}
