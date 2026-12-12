package com.grocery.grocery.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import com.grocery.grocery.domain.ItemClassification;
import com.grocery.grocery.domain.ItemUnit;

@ExtendWith(MockitoExtension.class)
class GroceryItemLifecycleUseCaseTest {

    private static final Instant CREATED = Instant.parse("2026-04-01T09:00:00Z");
    private static final Instant UPDATED = Instant.parse("2026-04-02T09:00:00Z");

    @Mock
    private GroceryItemRepository items;

    @Mock
    private CategoryGateway categories;

    @Test
    void updatesTheNameAndRejectsADuplicateInThatCategory() {
        when(items.findById(8L)).thenReturn(Optional.of(rice()));
        when(items.existsByCategoryIdAndNameKeyAndIdNot(3L, "basmati rice", 8L)).thenReturn(true);
        UpdateGroceryItemUseCase useCase = new UpdateGroceryItemUseCase(items, categories, Clock.fixed(UPDATED, ZoneOffset.UTC));

        assertThrows(DuplicateGroceryItemNameException.class,
                () -> useCase.execute(8L, null, "Basmati Rice", null, null, null));
        verify(items, never()).save(any());
    }

    @Test
    void deactivatesWithoutDeletingTheItem() {
        when(items.findById(8L)).thenReturn(Optional.of(rice()));
        when(items.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        DeactivateGroceryItemUseCase useCase = new DeactivateGroceryItemUseCase(items, Clock.fixed(UPDATED, ZoneOffset.UTC));

        GroceryItem deactivated = useCase.execute(8L);

        assertFalse(deactivated.active());
        assertEquals("Rice", deactivated.name());
        assertEquals(8L, deactivated.id());
    }

    @Test
    void refusesToActivateAnItemWhoseCategoryIsInactive() {
        GroceryItem inactive = rice().deactivate(CREATED);
        when(items.findById(8L)).thenReturn(Optional.of(inactive));
        when(categories.findById(3L)).thenReturn(Optional.of(new CategoryReference(3L, "Grains", false)));
        ActivateGroceryItemUseCase useCase = new ActivateGroceryItemUseCase(items, categories, Clock.fixed(UPDATED, ZoneOffset.UTC));

        assertEquals("The item's category is inactive.", assertThrows(GroceryRuleViolationException.class,
                () -> useCase.execute(8L)).getMessage());
        verify(items, never()).save(any());
    }

    @Test
    void activatesAnItemInAnActiveCategory() {
        GroceryItem inactive = rice().deactivate(CREATED);
        when(items.findById(8L)).thenReturn(Optional.of(inactive));
        when(categories.findById(3L)).thenReturn(Optional.of(new CategoryReference(3L, "Grains", true)));
        when(items.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        ActivateGroceryItemUseCase useCase = new ActivateGroceryItemUseCase(items, categories, Clock.fixed(UPDATED, ZoneOffset.UTC));

        assertTrue(useCase.execute(8L).active());
    }

    private static GroceryItem rice() {
        return new GroceryItem(8L, 3L, "Grains", "Rice", "rice", ItemClassification.ESSENTIAL,
                new BigDecimal("2.000"), ItemUnit.KG, true, CREATED, CREATED);
    }
}
