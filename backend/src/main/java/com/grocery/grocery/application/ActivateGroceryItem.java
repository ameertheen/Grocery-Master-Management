package com.grocery.grocery.application;

import com.grocery.grocery.domain.GroceryItem;

public interface ActivateGroceryItem {

    GroceryItem execute(long itemId);
}
