package com.grocery.category.infrastructure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.criteria.Predicate;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.CategoryPage;
import com.grocery.category.domain.CategoryQuery;
import com.grocery.category.domain.CategoryRepository;
import com.grocery.category.domain.DuplicateCategoryNameException;

@Repository
public class CategoryPersistenceAdapter implements CategoryRepository {

    private final CategoryJpaRepository categories;
    private final CategoryEntityMapper mapper = new CategoryEntityMapper();

    public CategoryPersistenceAdapter(CategoryJpaRepository categories) {
        this.categories = categories;
    }

    @Override
    public Optional<Category> findById(long id) {
        return categories.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsByNameKey(String nameKey) {
        return categories.existsByNameKey(nameKey);
    }

    @Override
    public boolean existsByNameKeyAndIdNot(String nameKey, long id) {
        return categories.existsByNameKeyAndIdNot(nameKey, id);
    }

    @Override
    public Category save(Category category) {
        try {
            if (category.id() == null) {
                return mapper.toDomain(categories.saveAndFlush(mapper.newEntity(category)));
            }
            CategoryEntity entity = categories.findById(category.id()).orElseThrow(CategoryNotFoundException::new);
            mapper.copy(category, entity);
            return mapper.toDomain(categories.saveAndFlush(entity));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCategoryNameException();
        }
    }

    @Override
    public CategoryPage find(CategoryQuery query) {
        Sort.Direction direction = query.direction() == CategoryQuery.Direction.ASC
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String property = query.sort() == CategoryQuery.Sort.NAME ? "name" : "updatedAt";
        Page<CategoryEntity> page = categories.findAll(specification(query), PageRequest.of(
                query.page(),
                query.size(),
                Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"))));
        return new CategoryPage(
                page.getContent().stream().map(mapper::toDomain).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    private Specification<CategoryEntity> specification(CategoryQuery query) {
        return (root, criteria, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.nameContains() != null && !query.nameContains().isEmpty()) {
                predicates.add(builder.like(root.get("nameKey"), likeContains(query.nameContains()), '\\'));
            }
            if (query.active() == CategoryQuery.ActiveFilter.ACTIVE) {
                predicates.add(builder.isTrue(root.get("active")));
            } else if (query.active() == CategoryQuery.ActiveFilter.INACTIVE) {
                predicates.add(builder.isFalse(root.get("active")));
            }
            if (predicates.isEmpty()) {
                return builder.conjunction();
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String likeContains(String folded) {
        String escaped = folded.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
