package com.grocery.category.application;

import com.grocery.category.domain.CategoryPage;
import com.grocery.category.domain.CategoryQuery;

public interface ListCategories {

    CategoryPage execute(CategoryQuery query);
}
