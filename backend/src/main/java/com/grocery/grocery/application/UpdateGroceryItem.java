package com.grocery.grocery.application;

import java.math.BigDecimal;

import com.grocery.grocery.domain.GroceryItem;

public interface UpdateGroceryItem {

    GroceryItem execute(long itemId,
                        Long categoryId,
                        String rawName,
                        String rawClassification,
                        BigDecimal rawQuantity,
                        String rawUnit);
}
