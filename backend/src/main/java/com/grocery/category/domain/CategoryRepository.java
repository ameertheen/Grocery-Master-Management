package com.grocery.category.domain;

import java.util.Optional;

public interface CategoryRepository {

    Optional<Category> findById(long id);

    boolean existsByNameKey(String nameKey);

    boolean existsByNameKeyAndIdNot(String nameKey, long id);

    Category save(Category category);

    CategoryPage find(CategoryQuery query);
}
