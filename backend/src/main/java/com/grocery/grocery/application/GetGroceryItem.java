package com.grocery.grocery.application;

import com.grocery.grocery.domain.GroceryItem;

public interface GetGroceryItem {

    GroceryItem execute(long itemId);
}
