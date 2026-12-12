package com.grocery.category.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.grocery.category.domain.CategoryQuery;
import com.grocery.exception.RequestValidationException;

class CategoryQueryParserTest {

    @Test
    void defaultsToActiveCategoriesSortedByName() {
        CategoryQuery query = CategoryQueryParser.parse(null, null, null, null, null, null);

        assertNull(query.nameContains());
        assertEquals(CategoryQuery.ActiveFilter.ACTIVE, query.active());
        assertEquals(0, query.page());
        assertEquals(20, query.size());
        assertEquals(CategoryQuery.Sort.NAME, query.sort());
        assertEquals(CategoryQuery.Direction.ASC, query.direction());
    }

    @Test
    void acceptsInactiveAndAllFilters() {
        assertEquals(CategoryQuery.ActiveFilter.INACTIVE,
                CategoryQueryParser.parse("  Milk ", "false", 1, 50, "updatedAt", "desc").active());
        assertEquals("milk", CategoryQueryParser.parse("  Milk ", "false", 1, 50, "updatedAt", "desc").nameContains());
        assertEquals(CategoryQuery.ActiveFilter.ALL,
                CategoryQueryParser.parse(null, "all", null, null, null, null).active());
    }

    @Test
    void rejectsUnknownFilterSortAndOversizedPage() {
        RequestValidationException exception = assertThrows(RequestValidationException.class,
                () -> CategoryQueryParser.parse(null, "yes", -1, 101, "id", "up"));

        assertEquals(5, exception.fields().size());
    }
}
