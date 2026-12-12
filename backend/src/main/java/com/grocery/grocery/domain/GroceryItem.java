package com.grocery.grocery.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record GroceryItem(
        Long id,
        long categoryId,
        String categoryName,
        String name,
        String nameKey,
        ItemClassification classification,
        BigDecimal defaultQuantity,
        ItemUnit unit,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public GroceryItem {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(nameKey, "nameKey");
        Objects.requireNonNull(classification, "classification");
        Objects.requireNonNull(defaultQuantity, "defaultQuantity");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static GroceryItem create(long categoryId,
                                      String categoryName,
                                      ItemName name,
                                      ItemClassification classification,
                                      BigDecimal defaultQuantity,
                                      ItemUnit unit,
                                      Instant now) {
        return new GroceryItem(null, categoryId, categoryName, name.display(), name.key(),
                classification, defaultQuantity, unit, true, now, now);
    }

    public GroceryItem rename(ItemName name, Instant now) {
        return new GroceryItem(id, categoryId, categoryName, name.display(), name.key(),
                classification, defaultQuantity, unit, active, createdAt, now);
    }

    public GroceryItem change(long categoryId,
                               String categoryName,
                               ItemName name,
                               ItemClassification classification,
                               BigDecimal defaultQuantity,
                               ItemUnit unit,
                               Instant now) {
        return new GroceryItem(id, categoryId, categoryName, name.display(), name.key(),
                classification, defaultQuantity, unit, active, createdAt, now);
    }

    public GroceryItem deactivate(Instant now) {
        if (!active) {
            return this;
        }
        return new GroceryItem(id, categoryId, categoryName, name, nameKey,
                classification, defaultQuantity, unit, false, createdAt, now);
    }

    public GroceryItem activate(Instant now) {
        if (active) {
            return this;
        }
        return new GroceryItem(id, categoryId, categoryName, name, nameKey,
                classification, defaultQuantity, unit, true, createdAt, now);
    }

    public GroceryItem withCategoryName(String categoryName) {
        return new GroceryItem(id, categoryId, categoryName, name, nameKey,
                classification, defaultQuantity, unit, active, createdAt, updatedAt);
    }
}
