package com.atomquest.portal.mapper;

import com.atomquest.portal.dto.checkin.CheckinResponse;
import com.atomquest.portal.model.CheckIn;

public final class CheckinMapper {

    private CheckinMapper() {
    }

    public static CheckinResponse toResponse(CheckIn checkIn) {
        return new CheckinResponse(
                checkIn.getId(),
                checkIn.getGoal().getId(),
                checkIn.getQuarter(),
                checkIn.getActualValue(),
                checkIn.getCompletionDate(),
                checkIn.getGoalStatus(),
                checkIn.getEmployeeNotes(),
                checkIn.getManagerComment(),
                checkIn.getComputedScore(),
                checkIn.getCreatedAt(),
                checkIn.getUpdatedAt()
        );
    }
}
