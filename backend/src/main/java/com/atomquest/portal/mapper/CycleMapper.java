package com.atomquest.portal.mapper;

import com.atomquest.portal.dto.cycle.CycleResponse;
import com.atomquest.portal.model.Cycle;

public final class CycleMapper {

    private CycleMapper() {
    }

    public static CycleResponse toResponse(Cycle cycle) {
        return new CycleResponse(
                cycle.getId(),
                cycle.getName(),
                cycle.getGoalSettingOpen(),
                cycle.getQ1Open(),
                cycle.getQ2Open(),
                cycle.getQ3Open(),
                cycle.getQ4Open(),
                cycle.isActive(),
                cycle.getCreatedAt()
        );
    }
}
