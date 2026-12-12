package com.grocery.category.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;

import com.grocery.category.domain.BulkCategoryCreate;
import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryRepository;
import com.grocery.category.domain.InvalidCategoryNamesException;

@ExtendWith(MockitoExtension.class)
class BulkCreateCategoriesUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-04-01T09:00:00Z");

    @Mock
    private CategoryRepository categories;

    @Test
    void createsUniqueNamesAndSkipsDuplicates() {
        when(categories.existsByNameKey("grains & rice")).thenReturn(false);
        when(categories.existsByNameKey("pulses & dals")).thenReturn(true);
        when(categories.save(any())).thenAnswer(invocation -> {
            Category category = invocation.getArgument(0);
            return new Category(1L, category.name(), category.nameKey(), true, NOW, NOW);
        });
        BulkCreateCategoriesUseCase useCase = new BulkCreateCategoriesUseCase(categories, Clock.fixed(NOW, ZoneOffset.UTC));

        BulkCategoryCreate result = useCase.execute(List.of(
                "  Grains & Rice ",
                "",
                "GRAINS & RICE",
                "Pulses & Dals"));

        assertEquals(1, result.created().size());
        assertEquals("Grains & Rice", result.created().getFirst().name());
        assertEquals(2, result.skipped().size());
        assertEquals("DUPLICATE_NAME", result.skipped().getFirst().reason());
        assertEquals("Pulses & Dals", result.skipped().get(1).name());
    }

    @Test
    void rejectsAnInvalidNameAndSavesNothing() {
        BulkCreateCategoriesUseCase useCase = new BulkCreateCategoriesUseCase(categories, Clock.fixed(NOW, ZoneOffset.UTC));

        InvalidCategoryNamesException exception = assertThrows(InvalidCategoryNamesException.class,
                () -> useCase.execute(List.of("Vegetables", "   ", "x".repeat(81))));

        assertEquals("names[2]", exception.violations().getFirst().field());
        verify(categories, never()).save(any());
    }
}
