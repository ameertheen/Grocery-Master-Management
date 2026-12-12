package com.grocery.category.web;

import java.util.List;

public record BulkCategoryResponse(List<CategoryResponse> created, List<SkippedCategoryResponse> skipped) {
}
