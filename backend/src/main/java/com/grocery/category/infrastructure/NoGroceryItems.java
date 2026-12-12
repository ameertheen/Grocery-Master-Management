package com.grocery.category.infrastructure;

import org.springframework.stereotype.Component;

import com.grocery.category.application.ActiveGroceryItemLookup;

/**
 * Grocery items are a later milestone, so no category has active items yet.
 * The grocery module replaces this adapter. Until then OD-9 cannot fire from stored rows.
 */
@Component
public class NoGroceryItems implements ActiveGroceryItemLookup {

    @Override
    public boolean hasActiveItems(long categoryId) {
        return false;
    }
}
