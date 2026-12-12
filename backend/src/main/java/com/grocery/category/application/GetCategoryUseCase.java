package com.grocery.category.application;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.CategoryRepository;

public final class GetCategoryUseCase implements GetCategory {

    private final CategoryRepository categories;

    public GetCategoryUseCase(CategoryRepository categories) {
        this.categories = categories;
    }

    @Override
    public Category execute(long categoryId) {
        return categories.findById(categoryId).orElseThrow(CategoryNotFoundException::new);
    }
}
