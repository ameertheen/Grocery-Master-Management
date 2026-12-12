package com.grocery.category.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CategoryNameTest {

    @Test
    void foldsCaseAndCollapsesWhitespace() {
        CategoryName name = CategoryName.parse("  Rice   and\tGrains  ");

        assertEquals("Rice and Grains", name.display());
        assertEquals("rice and grains", name.key());
    }

    @Test
    void sameKeyForDifferentCase() {
        assertEquals(CategoryName.parse("Grains").key(), CategoryName.parse("  GRAINS ").key());
    }

    @Test
    void rejectsBlankAndOversizedNames() {
        assertEquals("must not be blank", assertThrows(InvalidCategoryNameException.class,
                () -> CategoryName.parse("   ")).getMessage());
        assertEquals("must be at most 80 characters", assertThrows(InvalidCategoryNameException.class,
                () -> CategoryName.parse("a".repeat(81))).getMessage());
    }

    @Test
    void acceptsEightyCharacters() {
        String value = "a".repeat(80);
        assertEquals(value, CategoryName.parse(value).display());
    }

    @Test
    void foldsSearchFragments() {
        assertEquals("rice", CategoryName.foldSearch("  RICE  "));
        assertEquals("", CategoryName.foldSearch("   "));
    }
}
