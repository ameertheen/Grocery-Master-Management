package com.grocery.category.web;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BulkCreateCategoriesRequest(
        @NotNull(message = "must not be null")
        @Size(min = 1, max = 100, message = "must contain between 1 and 100 names")
        List<String> names) {
}
