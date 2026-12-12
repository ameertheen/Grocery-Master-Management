package com.grocery.grocery.domain;

import java.math.BigDecimal;

public final class ItemQuantity {

    private ItemQuantity() {
    }

    public static BigDecimal parse(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidGroceryItemException("defaultQuantity", "must be greater than 0");
        }
        if (value.scale() > 3) {
            throw new InvalidGroceryItemException("defaultQuantity", "must have at most 3 decimal places");
        }
        int integerDigits = value.precision() - Math.max(value.scale(), 0);
        if (integerDigits > 7) {
            throw new InvalidGroceryItemException("defaultQuantity", "must fit DECIMAL(10,3)");
        }
        return value;
    }
}
