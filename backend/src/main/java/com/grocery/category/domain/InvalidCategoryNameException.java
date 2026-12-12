package com.grocery.category.domain;

public class InvalidCategoryNameException extends RuntimeException {

    public InvalidCategoryNameException(String message) {
        super(message);
    }
}
