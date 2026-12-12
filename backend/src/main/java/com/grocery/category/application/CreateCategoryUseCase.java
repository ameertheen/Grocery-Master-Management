package com.grocery.category.application;

import java.time.Clock;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryName;
import com.grocery.category.domain.CategoryRepository;
import com.grocery.category.domain.DuplicateCategoryNameException;

public final class CreateCategoryUseCase implements CreateCategory {

    private final CategoryRepository categories;
    private final Clock clock;

    public CreateCategoryUseCase(CategoryRepository categories, Clock clock) {
        this.categories = categories;
        this.clock = clock;
    }

    @Override
    public Category execute(String rawName) {
        CategoryName name = CategoryName.parse(rawName);
        if (categories.existsByNameKey(name.key())) {
            throw new DuplicateCategoryNameException();
        }
        return categories.save(Category.create(name, clock.instant()));
    }
}
