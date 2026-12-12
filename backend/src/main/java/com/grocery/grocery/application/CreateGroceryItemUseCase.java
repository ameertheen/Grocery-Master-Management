package com.grocery.grocery.application;

import java.math.BigDecimal;
import java.time.Clock;

import com.grocery.grocery.domain.DuplicateGroceryItemNameException;
import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemRepository;
import com.grocery.grocery.domain.GroceryRuleViolationException;
import com.grocery.grocery.domain.ItemClassification;
import com.grocery.grocery.domain.ItemName;
import com.grocery.grocery.domain.ItemQuantity;
import com.grocery.grocery.domain.ItemUnit;

public final class CreateGroceryItemUseCase implements CreateGroceryItem {

    private final GroceryItemRepository items;
    private final CategoryGateway categories;
    private final Clock clock;

    public CreateGroceryItemUseCase(GroceryItemRepository items, CategoryGateway categories, Clock clock) {
        this.items = items;
        this.categories = categories;
        this.clock = clock;
    }

    @Override
    public GroceryItem execute(long categoryId, String rawName, String rawClassification, BigDecimal rawQuantity, String rawUnit) {
        CategoryReference category = requireActiveCategory(categoryId);
        ItemName name = ItemName.parse(rawName);
        ItemClassification classification = ItemClassification.parse(rawClassification);
        BigDecimal quantity = ItemQuantity.parse(rawQuantity);
        ItemUnit unit = ItemUnit.parse(rawUnit);
        if (items.existsByCategoryIdAndNameKey(category.id(), name.key())) {
            throw new DuplicateGroceryItemNameException();
        }
        return items.save(GroceryItem.create(category.id(), category.name(), name, classification, quantity, unit, clock.instant()));
    }

    private CategoryReference requireActiveCategory(long categoryId) {
        CategoryReference category = categories.findById(categoryId)
                .orElseThrow(() -> new GroceryRuleViolationException("The category does not exist."));
        if (!category.active()) {
            throw new GroceryRuleViolationException("The category is inactive.");
        }
        return category;
    }
}
