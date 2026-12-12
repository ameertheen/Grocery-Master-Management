package com.grocery.grocery.infrastructure;

import java.math.BigDecimal;
import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.grocery.grocery.application.ActivateGroceryItemUseCase;
import com.grocery.grocery.application.CategoryGateway;
import com.grocery.grocery.application.CreateGroceryItemUseCase;
import com.grocery.grocery.application.DeactivateGroceryItemUseCase;
import com.grocery.grocery.application.GetGroceryItemUseCase;
import com.grocery.grocery.application.ListGroceryItemsUseCase;
import com.grocery.grocery.application.UpdateGroceryItemUseCase;
import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemPage;
import com.grocery.grocery.domain.GroceryItemQuery;
import com.grocery.grocery.domain.GroceryItemRepository;

@Service
public class GroceryApplicationService {

    private final GroceryItemRepository items;
    private final CategoryGateway categories;
    private final Clock clock;

    public GroceryApplicationService(GroceryItemRepository items, CategoryGateway categories, Clock clock) {
        this.items = items;
        this.categories = categories;
        this.clock = clock;
    }

    @Transactional
    public GroceryItem create(long categoryId, String rawName, String rawClassification, BigDecimal rawQuantity, String rawUnit) {
        return new CreateGroceryItemUseCase(items, categories, clock)
                .execute(categoryId, rawName, rawClassification, rawQuantity, rawUnit);
    }

    @Transactional
    public GroceryItem update(long itemId, Long categoryId, String rawName, String rawClassification, BigDecimal rawQuantity, String rawUnit) {
        return new UpdateGroceryItemUseCase(items, categories, clock)
                .execute(itemId, categoryId, rawName, rawClassification, rawQuantity, rawUnit);
    }

    @Transactional(readOnly = true)
    public GroceryItem get(long itemId) {
        return new GetGroceryItemUseCase(items).execute(itemId);
    }

    @Transactional(readOnly = true)
    public GroceryItemPage list(GroceryItemQuery query) {
        return new ListGroceryItemsUseCase(items).execute(query);
    }

    @Transactional
    public GroceryItem deactivate(long itemId) {
        return new DeactivateGroceryItemUseCase(items, clock).execute(itemId);
    }

    @Transactional
    public GroceryItem activate(long itemId) {
        return new ActivateGroceryItemUseCase(items, categories, clock).execute(itemId);
    }
}
