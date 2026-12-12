package com.grocery.category.web;

import java.time.Instant;

import com.grocery.category.domain.Category;

public record CategoryResponse(
        long id,
        String name,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.id(),
                category.name(),
                category.active(),
                category.createdAt(),
                category.updatedAt());
    }
}
