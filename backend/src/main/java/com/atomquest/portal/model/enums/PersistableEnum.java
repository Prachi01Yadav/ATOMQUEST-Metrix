package com.atomquest.portal.model.enums;

/**
 * Enums persisted as lowercase string values to match the FastAPI / PostgreSQL schema.
 */
public interface PersistableEnum {

    String getValue();
}
