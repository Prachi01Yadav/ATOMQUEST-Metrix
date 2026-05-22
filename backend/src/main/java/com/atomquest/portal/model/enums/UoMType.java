package com.atomquest.portal.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum UoMType implements PersistableEnum {
    NUMERIC_MIN("numeric_min"),
    NUMERIC_MAX("numeric_max"),
    TIMELINE("timeline"),
    ZERO("zero");

    private final String value;

    UoMType(String value) {
        this.value = value;
    }

    @Override
    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static UoMType fromValue(String value) {
        for (UoMType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown UoM type: " + value);
    }
}
