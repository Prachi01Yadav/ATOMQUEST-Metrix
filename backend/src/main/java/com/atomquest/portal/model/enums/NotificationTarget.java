package com.atomquest.portal.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum NotificationTarget implements PersistableEnum {
    EMPLOYEE("employee"),
    MANAGER("manager"),
    HR("hr");

    private final String value;

    NotificationTarget(String value) {
        this.value = value;
    }

    @Override
    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static NotificationTarget fromValue(String value) {
        for (NotificationTarget target : values()) {
            if (target.value.equals(value)) {
                return target;
            }
        }
        throw new IllegalArgumentException("Unknown notification target: " + value);
    }
}
