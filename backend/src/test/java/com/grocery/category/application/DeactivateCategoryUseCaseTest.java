package com.grocery.category.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryInUseException;
import com.grocery.category.domain.CategoryRepository;

@ExtendWith(MockitoExtension.class)
class DeactivateCategoryUseCaseTest {

    private static final Instant CREATED = Instant.parse("2026-04-01T09:00:00Z");
    private static final Instant UPDATED = Instant.parse("2026-04-02T09:00:00Z");

    @Mock
    private CategoryRepository categories;

    @Mock
    private ActiveGroceryItemLookup itemUsage;

    @Test
    void deactivatesAnUnusedCategoryWithoutDeletingIt() {
        Category existing = new Category(3L, "Grains", "grains", true, CREATED, CREATED);
        when(categories.findById(3L)).thenReturn(Optional.of(existing));
        when(itemUsage.hasActiveItems(3L)).thenReturn(false);
        when(categories.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        DeactivateCategoryUseCase useCase = new DeactivateCategoryUseCase(
                categories, itemUsage, Clock.fixed(UPDATED, ZoneOffset.UTC));

        Category deactivated = useCase.execute(3L);

        assertFalse(deactivated.active());
        assertEquals(3L, deactivated.id());
        assertEquals("Grains", deactivated.name());
        assertEquals(UPDATED, deactivated.updatedAt());
    }

    @Test
    void rejectsDeactivationWhileActiveItemsRemain() {
        Category existing = new Category(3L, "Grains", "grains", true, CREATED, CREATED);
        when(categories.findById(3L)).thenReturn(Optional.of(existing));
        when(itemUsage.hasActiveItems(3L)).thenReturn(true);
        DeactivateCategoryUseCase useCase = new DeactivateCategoryUseCase(
                categories, itemUsage, Clock.fixed(UPDATED, ZoneOffset.UTC));

        assertThrows(CategoryInUseException.class, () -> useCase.execute(3L));
        verify(categories, never()).save(any());
    }

    @Test
    void leavesAnInactiveCategoryUnchanged() {
        Category existing = new Category(3L, "Grains", "grains", false, CREATED, CREATED);
        when(categories.findById(3L)).thenReturn(Optional.of(existing));
        DeactivateCategoryUseCase useCase = new DeactivateCategoryUseCase(
                categories, itemUsage, Clock.fixed(UPDATED, ZoneOffset.UTC));

        assertEquals(existing, useCase.execute(3L));
        verify(categories, never()).save(any());
        verify(itemUsage, never()).hasActiveItems(3L);
    }
}
