package com.grocery.grocery.infrastructure;

import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.ItemClassification;
import com.grocery.grocery.domain.ItemUnit;

final class GroceryItemEntityMapper {

    GroceryItemEntity newEntity(GroceryItem item) {
        GroceryItemEntity entity = new GroceryItemEntity();
        copy(item, entity);
        return entity;
    }

    void copy(GroceryItem item, GroceryItemEntity entity) {
        entity.setCategoryId(item.categoryId());
        entity.setName(item.name());
        entity.setNameKey(item.nameKey());
        entity.setClassification(item.classification().name());
        entity.setDefaultQuantity(item.defaultQuantity());
        entity.setUnit(item.unit().code());
        entity.setActive(item.active());
        entity.setCreatedAt(item.createdAt());
        entity.setUpdatedAt(item.updatedAt());
    }

    GroceryItem toDomain(GroceryItemEntity entity, String categoryName) {
        return new GroceryItem(
                entity.getId(),
                entity.getCategoryId(),
                categoryName,
                entity.getName(),
                entity.getNameKey(),
                ItemClassification.parse(entity.getClassification()),
                entity.getDefaultQuantity(),
                ItemUnit.parse(entity.getUnit()),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
