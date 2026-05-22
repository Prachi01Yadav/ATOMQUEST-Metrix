package com.atomquest.portal.mapper;

import com.atomquest.portal.dto.user.UserResponse;
import com.atomquest.portal.model.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getManager() != null ? user.getManager().getId() : null,
                user.getDepartment(),
                user.getCreatedAt()
        );
    }
}
