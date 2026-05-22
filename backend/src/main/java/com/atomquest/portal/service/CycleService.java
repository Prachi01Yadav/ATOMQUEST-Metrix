package com.atomquest.portal.service;

import com.atomquest.portal.dto.cycle.CycleCreateRequest;
import com.atomquest.portal.dto.cycle.CycleResponse;
import com.atomquest.portal.dto.cycle.CycleUpdateRequest;
import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.mapper.CycleMapper;
import com.atomquest.portal.model.Cycle;
import com.atomquest.portal.model.enums.Quarter;
import com.atomquest.portal.repository.CycleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CycleService {

    private final CycleRepository cycleRepository;

    @Transactional(readOnly = true)
    public List<CycleResponse> listCycles() {
        return cycleRepository.findAll().stream().map(CycleMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CycleResponse getActiveCycle() {
        return cycleRepository.findByActiveTrue()
                .map(CycleMapper::toResponse)
                .orElse(null);
    }

    public CycleResponse createCycle(CycleCreateRequest request) {
        if (Boolean.TRUE.equals(request.active())) {
            deactivateAll();
        }
        Cycle cycle = Cycle.builder()
                .name(request.name())
                .goalSettingOpen(request.goalSettingOpen())
                .q1Open(request.q1Open())
                .q2Open(request.q2Open())
                .q3Open(request.q3Open())
                .q4Open(request.q4Open())
                .active(request.active() != null && request.active())
                .build();
        return CycleMapper.toResponse(cycleRepository.save(cycle));
    }

    public CycleResponse updateCycle(UUID id, CycleUpdateRequest request) {
        Cycle cycle = cycleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        if (request.name() != null) {
            cycle.setName(request.name());
        }
        if (request.goalSettingOpen() != null) {
            cycle.setGoalSettingOpen(request.goalSettingOpen());
        }
        if (request.q1Open() != null) {
            cycle.setQ1Open(request.q1Open());
        }
        if (request.q2Open() != null) {
            cycle.setQ2Open(request.q2Open());
        }
        if (request.q3Open() != null) {
            cycle.setQ3Open(request.q3Open());
        }
        if (request.q4Open() != null) {
            cycle.setQ4Open(request.q4Open());
        }
        if (request.active() != null) {
            if (request.active()) {
                deactivateAll();
            }
            cycle.setActive(request.active());
        }
        return CycleMapper.toResponse(cycleRepository.save(cycle));
    }

    public CycleResponse activateCycle(UUID id) {
        Cycle cycle = cycleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        deactivateAll();
        cycle.setActive(true);
        return CycleMapper.toResponse(cycleRepository.save(cycle));
    }

    public static Quarter activeQuarter(Cycle cycle, LocalDate today) {
        if (today.compareTo(cycle.getQ4Open()) >= 0) {
            return Quarter.Q4;
        }
        if (today.compareTo(cycle.getQ3Open()) >= 0) {
            return Quarter.Q3;
        }
        if (today.compareTo(cycle.getQ2Open()) >= 0) {
            return Quarter.Q2;
        }
        return Quarter.Q1;
    }

    public static LocalDate quarterOpenDate(Cycle cycle, Quarter quarter) {
        return switch (quarter) {
            case Q1 -> cycle.getQ1Open();
            case Q2 -> cycle.getQ2Open();
            case Q3 -> cycle.getQ3Open();
            case Q4 -> cycle.getQ4Open();
        };
    }

    public static LocalDate nextQuarterOpenDate(Cycle cycle, Quarter quarter) {
        return switch (quarter) {
            case Q1 -> cycle.getQ2Open();
            case Q2 -> cycle.getQ3Open();
            case Q3 -> cycle.getQ4Open();
            case Q4 -> null;
        };
    }

    public static boolean isQuarterWindowOpen(Cycle cycle, Quarter quarter, LocalDate today, boolean forceOpen) {
        if (forceOpen) {
            return true;
        }
        LocalDate open = quarterOpenDate(cycle, quarter);
        LocalDate next = nextQuarterOpenDate(cycle, quarter);
        if (today.isBefore(open)) {
            return false;
        }
        return next == null || today.isBefore(next);
    }

    public static Integer daysUntilOpen(Cycle cycle, Quarter quarter, LocalDate today) {
        LocalDate open = quarterOpenDate(cycle, quarter);
        if (!today.isBefore(open)) {
            return null;
        }
        return (int) ChronoUnit.DAYS.between(today, open);
    }

    private void deactivateAll() {
        cycleRepository.findAll().forEach(c -> {
            if (c.isActive()) {
                c.setActive(false);
                cycleRepository.save(c);
            }
        });
    }
}
