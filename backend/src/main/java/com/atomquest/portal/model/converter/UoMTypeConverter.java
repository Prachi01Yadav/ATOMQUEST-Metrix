package com.atomquest.portal.model.converter;

import com.atomquest.portal.model.enums.UoMType;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class UoMTypeConverter extends PersistableEnumConverter<UoMType> {

    public UoMTypeConverter() {
        super(UoMType.class);
    }
}
