package com.atomquest.portal.model.converter;

import com.atomquest.portal.model.enums.CheckinGoalStatus;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class CheckinGoalStatusConverter extends PersistableEnumConverter<CheckinGoalStatus> {

    public CheckinGoalStatusConverter() {
        super(CheckinGoalStatus.class);
    }
}
