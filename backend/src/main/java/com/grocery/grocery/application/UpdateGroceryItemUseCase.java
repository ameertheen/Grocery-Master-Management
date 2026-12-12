package com.grocery.grocery.application;

import java.math.BigDecimal;
import java.time.Clock;

import com.grocery.grocery.domain.DuplicateGroceryItemNameException;
import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemNotFoundException;
import com.grocery.grocery.domain.GroceryItemRepository;
import com.grocery.grocery.domain.GroceryRuleViolationException;
import com.grocery.grocery.domain.ItemClassification;
import com.grocery.grocery.domain.ItemName;
import com.grocery.grocery.domain.ItemQuantity;
import com.grocery.grocery.domain.ItemUnit;

public final class UpdateGroceryItemUseCase implements UpdateGroceryItem {

    private final GroceryItemRepository items;
    private final CategoryGateway categories;
    private final Clock clock;

    public UpdateGroceryItemUseCase(GroceryItemRepository items, CategoryGateway categories, Clock clock) {
        this.items = items;
        this.categories = categories;
        this.clock = clock;
    }

    @Override
    public GroceryItem execute(long itemId,
                               Long categoryId,
                               String rawName,
                               String rawClassification,
                               BigDecimal rawQuantity,
                               String rawUnit) {
        GroceryItem existing = items.findById(itemId).orElseThrow(GroceryItemNotFoundException::new);
        long nextCategoryId = categoryId == null ? existing.categoryId() : categoryId;
        String categoryName = existing.categoryName();
        if (categoryId != null) {
            CategoryReference category = categories.findById(categoryId)
                    .orElseThrow(() -> new GroceryRuleViolationException("The category does not exist."));
            if (!category.active()) {
                throw new GroceryRuleViolationException("The category is inactive.");
            }
            categoryName = category.name();
        }
        ItemName name = ItemName.parse(rawName == null ? existing.name() : rawName);
        ItemClassification classification = rawClassification == null
                ? existing.classification()
                : ItemClassification.parse(rawClassification);
        BigDecimal quantity = rawQuantity == null ? existing.defaultQuantity() : ItemQuantity.parse(rawQuantity);
        ItemUnit unit = rawUnit == null ? existing.unit() : ItemUnit.parse(rawUnit);
        boolean identityChanged = nextCategoryId != existing.categoryId() || !name.key().equals(existing.nameKey());
        if (identityChanged && items.existsByCategoryIdAndNameKeyAndIdNot(nextCategoryId, name.key(), itemId)) {
            throw new DuplicateGroceryItemNameException();
        }
        if (!identityChanged
                && classification == existing.classification()
                && quantity.compareTo(existing.defaultQuantity()) == 0
                && unit == existing.unit()
                && name.display().equals(existing.name())) {
            return existing.withCategoryName(categoryName);
        }
        return items.save(existing.change(nextCategoryId, categoryName, name, classification, quantity, unit, clock.instant()));
    }
}
