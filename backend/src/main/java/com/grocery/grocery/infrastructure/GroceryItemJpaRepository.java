package com.grocery.grocery.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface GroceryItemJpaRepository extends JpaRepository<GroceryItemEntity, Long>, JpaSpecificationExecutor<GroceryItemEntity> {

    boolean existsByCategoryIdAndNameKey(Long categoryId, String nameKey);

    boolean existsByCategoryIdAndNameKeyAndIdNot(Long categoryId, String nameKey, Long id);

    boolean existsByCategoryIdAndActiveTrue(Long categoryId);
}
