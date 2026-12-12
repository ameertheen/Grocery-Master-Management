package com.grocery.grocery.domain;

import java.util.List;

public record GroceryItemPage(
        List<GroceryItem> items,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
