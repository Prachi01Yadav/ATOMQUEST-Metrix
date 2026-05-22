package com.atomquest.portal.model.converter;

import com.atomquest.portal.model.enums.GoalStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class GoalStatusConverter extends PersistableEnumConverter<GoalStatus> {

    public GoalStatusConverter() {
        super(GoalStatus.class);
    }
}
