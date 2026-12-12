package com.grocery.grocery.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.grocery.grocery.domain.DuplicateGroceryItemNameException;
import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemRepository;
import com.grocery.grocery.domain.GroceryRuleViolationException;
import com.grocery.grocery.domain.ItemUnit;

@ExtendWith(MockitoExtension.class)
class CreateGroceryItemUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-04-01T09:00:00Z");

    @Mock
    private GroceryItemRepository items;

    @Mock
    private CategoryGateway categories;

    @Test
    void createsAnItemInAnActiveCategory() {
        when(categories.findById(3L)).thenReturn(Optional.of(new CategoryReference(3L, "Grains", true)));
        when(items.existsByCategoryIdAndNameKey(3L, "basmati rice")).thenReturn(false);
        when(items.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CreateGroceryItemUseCase useCase = useCase();

        GroceryItem created = useCase.execute(3L, "  Basmati   Rice ", "ESSENTIAL", new BigDecimal("1.5"), "kg");

        assertEquals("Basmati Rice", created.name());
        assertEquals("basmati rice", created.nameKey());
        assertEquals("Grains", created.categoryName());
        assertEquals(ItemUnit.KG, created.unit());
        assertEquals(new BigDecimal("1.5"), created.defaultQuantity());
    }

    @Test
    void rejectsADuplicateNameInTheSameCategory() {
        when(categories.findById(3L)).thenReturn(Optional.of(new CategoryReference(3L, "Grains", true)));
        when(items.existsByCategoryIdAndNameKey(3L, "rice")).thenReturn(true);

        assertThrows(DuplicateGroceryItemNameException.class,
                () -> useCase().execute(3L, " RICE ", "OPTIONAL", BigDecimal.ONE, "kg"));
        verify(items, never()).save(any());
    }

    @Test
    void rejectsAMissingOrInactiveCategory() {
        when(categories.findById(9L)).thenReturn(Optional.empty());
        assertEquals("The category does not exist.", assertThrows(GroceryRuleViolationException.class,
                () -> useCase().execute(9L, "Rice", "ESSENTIAL", BigDecimal.ONE, "kg")).getMessage());

        when(categories.findById(4L)).thenReturn(Optional.of(new CategoryReference(4L, "Soap", false)));
        assertEquals("The category is inactive.", assertThrows(GroceryRuleViolationException.class,
                () -> useCase().execute(4L, "Rice", "ESSENTIAL", BigDecimal.ONE, "kg")).getMessage());
    }

    @Test
    void rejectsAnUnknownUnit() {
        when(categories.findById(3L)).thenReturn(Optional.of(new CategoryReference(3L, "Grains", true)));

        assertEquals("unit", assertThrows(com.grocery.grocery.domain.InvalidGroceryItemException.class,
                () -> useCase().execute(3L, "Rice", "ESSENTIAL", BigDecimal.ONE, "lb")).field());
    }

    private CreateGroceryItemUseCase useCase() {
        return new CreateGroceryItemUseCase(items, categories, Clock.fixed(NOW, ZoneOffset.UTC));
    }
}
