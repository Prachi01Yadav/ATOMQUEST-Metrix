package com.atomquest.portal.repository;

import com.atomquest.portal.model.Cycle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CycleRepository extends JpaRepository<Cycle, UUID> {

    Optional<Cycle> findByActiveTrue();

    boolean existsByActiveTrue();
}
