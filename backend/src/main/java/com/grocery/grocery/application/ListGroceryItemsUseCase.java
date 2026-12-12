package com.grocery.grocery.application;

import com.grocery.grocery.domain.GroceryItemPage;
import com.grocery.grocery.domain.GroceryItemQuery;
import com.grocery.grocery.domain.GroceryItemRepository;

public final class ListGroceryItemsUseCase implements ListGroceryItems {

    private final GroceryItemRepository items;

    public ListGroceryItemsUseCase(GroceryItemRepository items) {
        this.items = items;
    }

    @Override
    public GroceryItemPage execute(GroceryItemQuery query) {
        return items.find(query);
    }
}
