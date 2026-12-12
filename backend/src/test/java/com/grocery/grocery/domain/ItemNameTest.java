package com.grocery.grocery.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ItemNameTest {

    @Test
    void foldsCaseAndCollapsesWhitespace() {
        ItemName name = ItemName.parse("  Basmati   Rice ");

        assertEquals("Basmati Rice", name.display());
        assertEquals("basmati rice", name.key());
        assertEquals(ItemName.parse("BASMATI RICE").key(), name.key());
    }

    @Test
    void rejectsBlankAndOversizedNames() {
        assertEquals("must not be blank", assertThrows(InvalidGroceryItemException.class,
                () -> ItemName.parse("   ")).getMessage());
        assertEquals("must be at most 120 characters", assertThrows(InvalidGroceryItemException.class,
                () -> ItemName.parse("a".repeat(121))).getMessage());
    }
}
