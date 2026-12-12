package com.grocery.grocery.application;

import com.grocery.grocery.domain.GroceryItem;

public interface DeactivateGroceryItem {

    GroceryItem execute(long itemId);
}
