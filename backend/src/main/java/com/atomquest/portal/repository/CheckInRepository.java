package com.atomquest.portal.repository;

import com.atomquest.portal.model.CheckIn;
import com.atomquest.portal.model.enums.Quarter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CheckInRepository extends JpaRepository<CheckIn, UUID> {

    List<CheckIn> findByGoal_IdOrderByQuarterAsc(UUID goalId);

    Optional<CheckIn> findByGoal_IdAndQuarter(UUID goalId, Quarter quarter);

    List<CheckIn> findByGoal_Id(UUID goalId);

    void deleteByGoal_Id(UUID goalId);
}
