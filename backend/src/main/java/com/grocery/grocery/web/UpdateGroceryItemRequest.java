package com.grocery.grocery.web;

import java.math.BigDecimal;

import tools.jackson.databind.annotation.JsonDeserialize;

@ValidGroceryItemUpdate
public record UpdateGroceryItemRequest(
        Long categoryId,
        @ValidItemName String name,
        @ValidItemClassification String classification,
        @ValidItemQuantity
        @JsonDeserialize(using = JsonQuantityDeserializer.class)
        BigDecimal defaultQuantity,
        @ValidItemUnit String unit) {
}
