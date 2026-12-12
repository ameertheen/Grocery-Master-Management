package com.grocery.grocery.domain;

public class GroceryRuleViolationException extends RuntimeException {

    public GroceryRuleViolationException(String message) {
        super(message);
    }
}
