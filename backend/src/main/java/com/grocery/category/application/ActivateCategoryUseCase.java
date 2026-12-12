package com.grocery.category.application;

import java.time.Clock;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.CategoryRepository;

public final class ActivateCategoryUseCase implements ActivateCategory {

    private final CategoryRepository categories;
    private final Clock clock;

    public ActivateCategoryUseCase(CategoryRepository categories, Clock clock) {
        this.categories = categories;
        this.clock = clock;
    }

    @Override
    public Category execute(long categoryId) {
        Category existing = categories.findById(categoryId).orElseThrow(CategoryNotFoundException::new);
        if (existing.active()) {
            return existing;
        }
        return categories.save(existing.activate(clock.instant()));
    }
}
