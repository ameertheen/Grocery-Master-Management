package com.grocery.category.application;

import java.time.Clock;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryInUseException;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.CategoryRepository;

public final class DeactivateCategoryUseCase implements DeactivateCategory {

    private final CategoryRepository categories;
    private final ActiveGroceryItemLookup itemUsage;
    private final Clock clock;

    public DeactivateCategoryUseCase(CategoryRepository categories, ActiveGroceryItemLookup itemUsage, Clock clock) {
        this.categories = categories;
        this.itemUsage = itemUsage;
        this.clock = clock;
    }

    @Override
    public Category execute(long categoryId) {
        Category existing = categories.findById(categoryId).orElseThrow(CategoryNotFoundException::new);
        if (!existing.active()) {
            return existing;
        }
        if (itemUsage.hasActiveItems(categoryId)) {
            throw new CategoryInUseException();
        }
        return categories.save(existing.deactivate(clock.instant()));
    }
}
