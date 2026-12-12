package com.grocery.grocery.domain;

import java.util.Optional;

public interface GroceryItemRepository {

    Optional<GroceryItem> findById(long id);

    boolean existsByCategoryIdAndNameKey(long categoryId, String nameKey);

    boolean existsByCategoryIdAndNameKeyAndIdNot(long categoryId, String nameKey, long id);

    boolean existsActiveInCategory(long categoryId);

    GroceryItem save(GroceryItem item);

    GroceryItemPage find(GroceryItemQuery query);
}
