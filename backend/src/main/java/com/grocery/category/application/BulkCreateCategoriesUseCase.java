package com.grocery.category.application;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.grocery.category.domain.BulkCategoryCreate;
import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryName;
import com.grocery.category.domain.CategoryRepository;
import com.grocery.category.domain.InvalidCategoryNameException;
import com.grocery.category.domain.InvalidCategoryNamesException;
import com.grocery.category.domain.InvalidCategoryNamesException.Violation;
import com.grocery.category.domain.SkippedCategoryName;

public final class BulkCreateCategoriesUseCase implements BulkCreateCategories {

    static final String DUPLICATE_NAME = "DUPLICATE_NAME";

    private final CategoryRepository categories;
    private final Clock clock;

    public BulkCreateCategoriesUseCase(CategoryRepository categories, Clock clock) {
        this.categories = categories;
        this.clock = clock;
    }

    @Override
    public BulkCategoryCreate execute(List<String> rawNames) {
        List<Violation> violations = new ArrayList<>();
        List<ParsedLine> parsed = new ArrayList<>();
        for (int index = 0; index < rawNames.size(); index++) {
            String raw = rawNames.get(index);
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                parsed.add(new ParsedLine(CategoryName.parse(raw)));
            } catch (InvalidCategoryNameException exception) {
                violations.add(new Violation("names[" + index + "]", exception.getMessage()));
            }
        }
        if (!violations.isEmpty()) {
            throw new InvalidCategoryNamesException(violations);
        }
        if (parsed.isEmpty()) {
            throw new InvalidCategoryNamesException(List.of(new Violation("names", "must include a category name")));
        }

        Map<String, CategoryName> unique = new LinkedHashMap<>();
        List<SkippedCategoryName> skipped = new ArrayList<>();
        for (ParsedLine line : parsed) {
            CategoryName name = line.name();
            if (unique.containsKey(name.key())) {
                skipped.add(new SkippedCategoryName(name.display(), DUPLICATE_NAME));
                continue;
            }
            unique.put(name.key(), name);
        }

        List<Category> created = new ArrayList<>();
        for (CategoryName name : unique.values()) {
            if (categories.existsByNameKey(name.key())) {
                skipped.add(new SkippedCategoryName(name.display(), DUPLICATE_NAME));
                continue;
            }
            created.add(categories.save(Category.create(name, clock.instant())));
        }
        return new BulkCategoryCreate(created, skipped);
    }

    private record ParsedLine(CategoryName name) {
    }
}
