package com.grocery.exception;

import java.util.List;

import com.grocery.response.ApiErrorResponse.FieldViolation;

public class RequestValidationException extends RuntimeException {

    private final List<FieldViolation> fields;

    public RequestValidationException(List<FieldViolation> fields) {
        super("Request validation failed.");
        this.fields = List.copyOf(fields);
    }

    public List<FieldViolation> fields() {
        return fields;
    }
}
