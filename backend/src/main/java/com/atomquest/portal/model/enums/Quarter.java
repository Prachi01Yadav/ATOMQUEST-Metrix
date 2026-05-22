package com.atomquest.portal.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Quarter implements PersistableEnum {
    Q1("Q1"),
    Q2("Q2"),
    Q3("Q3"),
    Q4("Q4");

    private final String value;

    Quarter(String value) {
        this.value = value;
    }

    @Override
    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static Quarter fromValue(String value) {
        for (Quarter quarter : values()) {
            if (quarter.value.equals(value)) {
                return quarter;
            }
        }
        throw new IllegalArgumentException("Unknown quarter: " + value);
    }
}
