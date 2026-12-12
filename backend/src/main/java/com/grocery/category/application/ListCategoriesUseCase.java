package com.grocery.category.application;

import com.grocery.category.domain.CategoryPage;
import com.grocery.category.domain.CategoryQuery;
import com.grocery.category.domain.CategoryRepository;

public final class ListCategoriesUseCase implements ListCategories {

    private final CategoryRepository categories;

    public ListCategoriesUseCase(CategoryRepository categories) {
        this.categories = categories;
    }

    @Override
    public CategoryPage execute(CategoryQuery query) {
        return categories.find(query);
    }
}
