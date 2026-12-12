package com.grocery.grocery.web;

import java.math.BigDecimal;
import java.time.Instant;

import com.grocery.grocery.domain.GroceryItem;

public record GroceryItemResponse(
        long id,
        long categoryId,
        String categoryName,
        String name,
        String classification,
        BigDecimal defaultQuantity,
        String unit,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static GroceryItemResponse from(GroceryItem item) {
        return new GroceryItemResponse(
                item.id(),
                item.categoryId(),
                item.categoryName(),
                item.name(),
                item.classification().name(),
                item.defaultQuantity(),
                item.unit().code(),
                item.active(),
                item.createdAt(),
                item.updatedAt());
    }
}
