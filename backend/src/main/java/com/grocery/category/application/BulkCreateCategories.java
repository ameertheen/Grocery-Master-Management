package com.grocery.category.application;

import java.util.List;

import com.grocery.category.domain.BulkCategoryCreate;

public interface BulkCreateCategories {

    BulkCategoryCreate execute(List<String> rawNames);
}
