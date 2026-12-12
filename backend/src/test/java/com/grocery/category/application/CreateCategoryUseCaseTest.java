package com.grocery.category.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryRepository;
import com.grocery.category.domain.DuplicateCategoryNameException;

@ExtendWith(MockitoExtension.class)
class CreateCategoryUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-04-01T09:00:00Z");

    @Mock
    private CategoryRepository categories;

    @Test
    void storesANormalizedActiveCategory() {
        when(categories.existsByNameKey("rice and grains")).thenReturn(false);
        when(categories.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CreateCategoryUseCase useCase = new CreateCategoryUseCase(categories, Clock.fixed(NOW, ZoneOffset.UTC));

        Category created = useCase.execute("  Rice   and Grains ");

        ArgumentCaptor<Category> saved = ArgumentCaptor.forClass(Category.class);
        verify(categories).save(saved.capture());
        assertEquals("Rice and Grains", saved.getValue().name());
        assertEquals("rice and grains", saved.getValue().nameKey());
        assertTrue(saved.getValue().active());
        assertEquals(NOW, saved.getValue().createdAt());
        assertEquals("Rice and Grains", created.name());
    }

    @Test
    void rejectsADuplicateNameIgnoringCaseAndWhitespace() {
        when(categories.existsByNameKey("grains")).thenReturn(true);
        CreateCategoryUseCase useCase = new CreateCategoryUseCase(categories, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThrows(DuplicateCategoryNameException.class, () -> useCase.execute("  GRAINS "));
        verify(categories, never()).save(any());
    }
}
