package com.atomquest.portal.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final Object detail;

    public ApiException(HttpStatus status, String detail) {
        super(detail);
        this.status = status;
        this.detail = detail;
    }

    public ApiException(HttpStatus status, Object detail) {
        super(detail != null ? detail.toString() : status.getReasonPhrase());
        this.status = status;
        this.detail = detail;
    }
}
