package com.atomquest.portal.repository;

import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.enums.GoalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GoalRepository extends JpaRepository<Goal, UUID> {

    List<Goal> findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(UUID employeeId, UUID cycleId);

    List<Goal> findByEmployee_IdAndCycle_IdAndStatusOrderByCreatedAtAsc(
            UUID employeeId, UUID cycleId, GoalStatus status);

    List<Goal> findByEmployee_IdAndCycle_IdAndStatusInOrderByCreatedAtAsc(
            UUID employeeId, UUID cycleId, List<GoalStatus> statuses);

    List<Goal> findByEmployee_IdAndCycle_IdAndStatus(UUID employeeId, UUID cycleId, GoalStatus status);

    List<Goal> findByCycle_Id(UUID cycleId);

    List<Goal> findByCycle_IdAndStatus(UUID cycleId, GoalStatus status);

    List<Goal> findByEmployee_Id(UUID employeeId);

    List<Goal> findByStatus(GoalStatus status);

    long countByEmployee_IdAndCycle_Id(UUID employeeId, UUID cycleId);
}
