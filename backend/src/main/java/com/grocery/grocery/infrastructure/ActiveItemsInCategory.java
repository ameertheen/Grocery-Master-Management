package com.grocery.grocery.infrastructure;

import org.springframework.stereotype.Component;

import com.grocery.category.application.ActiveGroceryItemLookup;

@Component
public class ActiveItemsInCategory implements ActiveGroceryItemLookup {

    private final GroceryItemJpaRepository items;

    public ActiveItemsInCategory(GroceryItemJpaRepository items) {
        this.items = items;
    }

    @Override
    public boolean hasActiveItems(long categoryId) {
        return items.existsByCategoryIdAndActiveTrue(categoryId);
    }
}
