package com.grocery.grocery.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class ItemQuantityTest {

    @Test
    void acceptsAPositiveQuantityWithAtMostThreeDecimalPlaces() {
        assertEquals(new BigDecimal("1.500"), ItemQuantity.parse(new BigDecimal("1.500")));
    }

    @Test
    void rejectsNonPositiveAndOverScaleQuantities() {
        assertEquals("must be greater than 0", assertThrows(InvalidGroceryItemException.class,
                () -> ItemQuantity.parse(BigDecimal.ZERO)).getMessage());
        assertEquals("must be greater than 0", assertThrows(InvalidGroceryItemException.class,
                () -> ItemQuantity.parse(new BigDecimal("-1"))).getMessage());
        assertEquals("must have at most 3 decimal places", assertThrows(InvalidGroceryItemException.class,
                () -> ItemQuantity.parse(new BigDecimal("1.2345"))).getMessage());
    }
}
