package com.grocery.grocery.domain;

public class InvalidGroceryItemException extends RuntimeException {

    private final String field;

    public InvalidGroceryItemException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
