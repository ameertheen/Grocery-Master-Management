package com.grocery.grocery.web;

import java.math.BigDecimal;

import tools.jackson.databind.annotation.JsonDeserialize;

import jakarta.validation.constraints.NotNull;

public record CreateGroceryItemRequest(
        @NotNull(message = "must not be null") Long categoryId,
        @NotNull(message = "must not be blank") @ValidItemName String name,
        @NotNull(message = "must not be blank") @ValidItemClassification String classification,
        @NotNull(message = "must be greater than 0")
        @ValidItemQuantity
        @JsonDeserialize(using = JsonQuantityDeserializer.class)
        BigDecimal defaultQuantity,
        @NotNull(message = "must not be blank") @ValidItemUnit String unit) {
}
