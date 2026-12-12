package com.grocery.category.domain;

import java.util.List;

public record CategoryPage(
        List<Category> items,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
