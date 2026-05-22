package com.atomquest.portal.model.converter;

import com.atomquest.portal.model.enums.Role;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RoleConverter extends PersistableEnumConverter<Role> {

    public RoleConverter() {
        super(Role.class);
    }
}
