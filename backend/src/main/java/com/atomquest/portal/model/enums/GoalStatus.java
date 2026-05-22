package com.atomquest.portal.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum GoalStatus implements PersistableEnum {
    DRAFT("draft"),
    SUBMITTED("submitted"),
    APPROVED("approved"),
    RETURNED("returned"),
    LOCKED("locked");

    private final String value;

    GoalStatus(String value) {
        this.value = value;
    }

    @Override
    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static GoalStatus fromValue(String value) {
        for (GoalStatus status : values()) {
            if (status.value.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown goal status: " + value);
    }
}
