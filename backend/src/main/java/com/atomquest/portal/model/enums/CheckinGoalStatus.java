package com.atomquest.portal.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum CheckinGoalStatus implements PersistableEnum {
    NOT_STARTED("not_started"),
    ON_TRACK("on_track"),
    COMPLETED("completed");

    private final String value;

    CheckinGoalStatus(String value) {
        this.value = value;
    }

    @Override
    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static CheckinGoalStatus fromValue(String value) {
        for (CheckinGoalStatus status : values()) {
            if (status.value.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown check-in goal status: " + value);
    }
}
