package com.grocery.category.application;

import java.time.Clock;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryName;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.CategoryRepository;
import com.grocery.category.domain.DuplicateCategoryNameException;

public final class UpdateCategoryUseCase implements UpdateCategory {

    private final CategoryRepository categories;
    private final Clock clock;

    public UpdateCategoryUseCase(CategoryRepository categories, Clock clock) {
        this.categories = categories;
        this.clock = clock;
    }

    @Override
    public Category execute(long categoryId, String rawName) {
        Category existing = categories.findById(categoryId).orElseThrow(CategoryNotFoundException::new);
        CategoryName name = CategoryName.parse(rawName);
        if (existing.name().equals(name.display()) && existing.nameKey().equals(name.key())) {
            return existing;
        }
        if (categories.existsByNameKeyAndIdNot(name.key(), categoryId)) {
            throw new DuplicateCategoryNameException();
        }
        return categories.save(existing.rename(name, clock.instant()));
    }
}
