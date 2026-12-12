package com.grocery.category.domain;

import java.util.List;

public class InvalidCategoryNamesException extends RuntimeException {

    private final List<Violation> violations;

    public InvalidCategoryNamesException(List<Violation> violations) {
        super("Request validation failed.");
        this.violations = List.copyOf(violations);
    }

    public List<Violation> violations() {
        return violations;
    }

    public record Violation(String field, String message) {
    }
}
