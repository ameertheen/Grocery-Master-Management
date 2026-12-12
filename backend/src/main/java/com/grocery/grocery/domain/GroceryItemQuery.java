package com.grocery.grocery.domain;

import java.util.Objects;

public record GroceryItemQuery(
        String nameContains,
        Long categoryId,
        ItemClassification classification,
        ActiveFilter active,
        int page,
        int size,
        Sort sort,
        Direction direction) {

    public GroceryItemQuery {
        Objects.requireNonNull(active, "active");
        Objects.requireNonNull(sort, "sort");
        Objects.requireNonNull(direction, "direction");
        if (page < 0) {
            throw new IllegalArgumentException("page");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("size");
        }
    }

    public enum ActiveFilter {
        ACTIVE,
        INACTIVE,
        ALL
    }

    public enum Sort {
        NAME,
        UPDATED_AT
    }

    public enum Direction {
        ASC,
        DESC
    }
}
