package com.grocery.category.infrastructure;

import com.grocery.category.domain.Category;

final class CategoryEntityMapper {

    CategoryEntity newEntity(Category category) {
        CategoryEntity entity = new CategoryEntity();
        copy(category, entity);
        return entity;
    }

    void copy(Category category, CategoryEntity entity) {
        entity.setName(category.name());
        entity.setNameKey(category.nameKey());
        entity.setActive(category.active());
        entity.setCreatedAt(category.createdAt());
        entity.setUpdatedAt(category.updatedAt());
    }

    Category toDomain(CategoryEntity entity) {
        return new Category(
                entity.getId(),
                entity.getName(),
                entity.getNameKey(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
