package com.grocery.category.domain;

import java.util.List;

public record BulkCategoryCreate(List<Category> created, List<SkippedCategoryName> skipped) {

    public BulkCategoryCreate {
        created = List.copyOf(created);
        skipped = List.copyOf(skipped);
    }
}
