package com.atomquest.portal.model.converter;

import com.atomquest.portal.model.enums.Quarter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class QuarterConverter extends PersistableEnumConverter<Quarter> {

    public QuarterConverter() {
        super(Quarter.class);
    }
}
