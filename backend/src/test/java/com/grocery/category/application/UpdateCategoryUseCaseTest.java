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
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.CategoryRepository;
import com.grocery.category.domain.DuplicateCategoryNameException;

@ExtendWith(MockitoExtension.class)
class UpdateCategoryUseCaseTest {

    private static final Instant CREATED = Instant.parse("2026-04-01T09:00:00Z");
    private static final Instant UPDATED = Instant.parse("2026-04-02T09:00:00Z");

    @Mock
    private CategoryRepository categories;

    @Test
    void renamesAndKeepsTheActiveFlag() {
        Category existing = new Category(4L, "Grains", "grains", false, CREATED, CREATED);
        when(categories.findById(4L)).thenReturn(Optional.of(existing));
        when(categories.existsByNameKeyAndIdNot("rice", 4L)).thenReturn(false);
        when(categories.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        UpdateCategoryUseCase useCase = new UpdateCategoryUseCase(categories, Clock.fixed(UPDATED, ZoneOffset.UTC));

        Category updated = useCase.execute(4L, " Rice ");

        ArgumentCaptor<Category> saved = ArgumentCaptor.forClass(Category.class);
        verify(categories).save(saved.capture());
        assertEquals("Rice", saved.getValue().name());
        assertEquals(false, saved.getValue().active());
        assertEquals(CREATED, saved.getValue().createdAt());
        assertEquals(UPDATED, updated.updatedAt());
    }

    @Test
    void rejectsANameUsedByAnotherCategory() {
        Category existing = new Category(4L, "Grains", "grains", true, CREATED, CREATED);
        when(categories.findById(4L)).thenReturn(Optional.of(existing));
        when(categories.existsByNameKeyAndIdNot("rice", 4L)).thenReturn(true);
        UpdateCategoryUseCase useCase = new UpdateCategoryUseCase(categories, Clock.fixed(UPDATED, ZoneOffset.UTC));

        assertThrows(DuplicateCategoryNameException.class, () -> useCase.execute(4L, "RICE"));
        verify(categories, never()).save(any());
    }

    @Test
    void missingCategoryIsNotFound() {
        when(categories.findById(9L)).thenReturn(Optional.empty());
        UpdateCategoryUseCase useCase = new UpdateCategoryUseCase(categories, Clock.fixed(UPDATED, ZoneOffset.UTC));

        assertThrows(CategoryNotFoundException.class, () -> useCase.execute(9L, "Rice"));
    }
}
