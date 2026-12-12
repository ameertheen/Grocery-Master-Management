package com.grocery.grocery.application;

import java.math.BigDecimal;

import com.grocery.grocery.domain.GroceryItem;

public interface CreateGroceryItem {

    GroceryItem execute(long categoryId, String rawName, String rawClassification, BigDecimal rawQuantity, String rawUnit);
}
