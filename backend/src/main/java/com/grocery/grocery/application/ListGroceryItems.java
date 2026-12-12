package com.grocery.grocery.application;

import com.grocery.grocery.domain.GroceryItemPage;
import com.grocery.grocery.domain.GroceryItemQuery;

public interface ListGroceryItems {

    GroceryItemPage execute(GroceryItemQuery query);
}
