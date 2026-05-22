package com.atomquest.portal.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum EscalationRuleType implements PersistableEnum {
    GOAL_NOT_SUBMITTED("goal_not_submitted"),
    GOAL_NOT_APPROVED("goal_not_approved"),
    CHECKIN_NOT_DONE("checkin_not_done");

    private final String value;

    EscalationRuleType(String value) {
        this.value = value;
    }

    @Override
    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static EscalationRuleType fromValue(String value) {
        for (EscalationRuleType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown escalation rule type: " + value);
    }
}
