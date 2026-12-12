package com.grocery.grocery.application;

import java.time.Clock;

import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemNotFoundException;
import com.grocery.grocery.domain.GroceryItemRepository;
import com.grocery.grocery.domain.GroceryRuleViolationException;

public final class ActivateGroceryItemUseCase implements ActivateGroceryItem {

    private final GroceryItemRepository items;
    private final CategoryGateway categories;
    private final Clock clock;

    public ActivateGroceryItemUseCase(GroceryItemRepository items, CategoryGateway categories, Clock clock) {
        this.items = items;
        this.categories = categories;
        this.clock = clock;
    }

    @Override
    public GroceryItem execute(long itemId) {
        GroceryItem existing = items.findById(itemId).orElseThrow(GroceryItemNotFoundException::new);
        if (existing.active()) {
            return existing;
        }
        CategoryReference category = categories.findById(existing.categoryId())
                .orElseThrow(() -> new GroceryRuleViolationException("The category does not exist."));
        if (!category.active()) {
            throw new GroceryRuleViolationException("The item's category is inactive.");
        }
        return items.save(existing.activate(clock.instant()).withCategoryName(category.name()));
    }
}
