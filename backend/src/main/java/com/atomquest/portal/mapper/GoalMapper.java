package com.atomquest.portal.mapper;

import com.atomquest.portal.dto.goal.GoalResponse;
import com.atomquest.portal.model.Goal;

public final class GoalMapper {

    private GoalMapper() {
    }

    public static GoalResponse toResponse(Goal goal) {
        return new GoalResponse(
                goal.getId(),
                goal.getEmployee().getId(),
                goal.getCycle().getId(),
                goal.getThrustArea(),
                goal.getTitle(),
                goal.getDescription(),
                goal.getUomType(),
                goal.getTargetValue(),
                goal.getTargetDate(),
                goal.getWeightage(),
                goal.getStatus(),
                goal.isShared(),
                goal.getSharedBy() != null ? goal.getSharedBy().getId() : null,
                goal.getPrimarySharedGoal() != null ? goal.getPrimarySharedGoal().getId() : null,
                goal.getBlockchainTxHash(),
                goal.isBlockchainVerified(),
                goal.getManagerReturnComment(),
                goal.getCreatedAt(),
                goal.getUpdatedAt(),
                goal.getLockedAt()
        );
    }
}
