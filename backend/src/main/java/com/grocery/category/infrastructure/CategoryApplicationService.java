package com.grocery.category.infrastructure;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.grocery.category.application.ActivateCategoryUseCase;
import com.grocery.category.application.ActiveGroceryItemLookup;
import com.grocery.category.application.BulkCreateCategoriesUseCase;
import com.grocery.category.application.CreateCategoryUseCase;
import com.grocery.category.application.DeactivateCategoryUseCase;
import com.grocery.category.application.GetCategoryUseCase;
import com.grocery.category.application.ListCategoriesUseCase;
import com.grocery.category.application.UpdateCategoryUseCase;
import com.grocery.category.domain.BulkCategoryCreate;
import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryPage;
import com.grocery.category.domain.CategoryQuery;
import com.grocery.category.domain.CategoryRepository;

/**
 * Transaction boundary for category use cases. The use case types themselves do not import Spring.
 */
@Service
public class CategoryApplicationService {

    private final CategoryRepository categories;
    private final ActiveGroceryItemLookup itemUsage;
    private final Clock clock;

    public CategoryApplicationService(CategoryRepository categories, ActiveGroceryItemLookup itemUsage, Clock clock) {
        this.categories = categories;
        this.itemUsage = itemUsage;
        this.clock = clock;
    }

    @Transactional
    public Category create(String rawName) {
        return new CreateCategoryUseCase(categories, clock).execute(rawName);
    }

    @Transactional
    public BulkCategoryCreate createBulk(List<String> rawNames) {
        return new BulkCreateCategoriesUseCase(categories, clock).execute(rawNames);
    }

    @Transactional
    public Category update(long categoryId, String rawName) {
        return new UpdateCategoryUseCase(categories, clock).execute(categoryId, rawName);
    }

    @Transactional(readOnly = true)
    public Category get(long categoryId) {
        return new GetCategoryUseCase(categories).execute(categoryId);
    }

    @Transactional(readOnly = true)
    public CategoryPage list(CategoryQuery query) {
        return new ListCategoriesUseCase(categories).execute(query);
    }

    @Transactional
    public Category deactivate(long categoryId) {
        return new DeactivateCategoryUseCase(categories, itemUsage, clock).execute(categoryId);
    }

    @Transactional
    public Category activate(long categoryId) {
        return new ActivateCategoryUseCase(categories, clock).execute(categoryId);
    }
}
