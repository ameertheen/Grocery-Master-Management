package com.grocery.grocery.application;

import java.time.Clock;

import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemNotFoundException;
import com.grocery.grocery.domain.GroceryItemRepository;

public final class DeactivateGroceryItemUseCase implements DeactivateGroceryItem {

    private final GroceryItemRepository items;
    private final Clock clock;

    public DeactivateGroceryItemUseCase(GroceryItemRepository items, Clock clock) {
        this.items = items;
        this.clock = clock;
    }

    @Override
    public GroceryItem execute(long itemId) {
        GroceryItem existing = items.findById(itemId).orElseThrow(GroceryItemNotFoundException::new);
        if (!existing.active()) {
            return existing;
        }
        return items.save(existing.deactivate(clock.instant()));
    }
}
