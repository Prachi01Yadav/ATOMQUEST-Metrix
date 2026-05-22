package com.atomquest.portal.repository;

import com.atomquest.portal.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    List<AuditLog> findByGoal_IdOrderByTimestampDesc(UUID goalId);

    List<AuditLog> findAllByOrderByTimestampDesc();

    long countByGoal_IdAndChangeType(UUID goalId, String changeType);
}
