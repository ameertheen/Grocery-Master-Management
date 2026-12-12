package com.grocery.grocery.application;

import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemNotFoundException;
import com.grocery.grocery.domain.GroceryItemRepository;

public final class GetGroceryItemUseCase implements GetGroceryItem {

    private final GroceryItemRepository items;

    public GetGroceryItemUseCase(GroceryItemRepository items) {
        this.items = items;
    }

    @Override
    public GroceryItem execute(long itemId) {
        return items.findById(itemId).orElseThrow(GroceryItemNotFoundException::new);
    }
}
