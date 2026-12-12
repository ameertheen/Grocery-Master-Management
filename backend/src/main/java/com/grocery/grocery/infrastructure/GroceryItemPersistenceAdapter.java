package com.grocery.grocery.infrastructure;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.persistence.criteria.Predicate;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.grocery.grocery.domain.DuplicateGroceryItemNameException;
import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemNotFoundException;
import com.grocery.grocery.domain.GroceryItemPage;
import com.grocery.grocery.domain.GroceryItemQuery;
import com.grocery.grocery.domain.GroceryItemRepository;

@Repository
public class GroceryItemPersistenceAdapter implements GroceryItemRepository {

    private final GroceryItemJpaRepository items;
    private final JdbcTemplate jdbcTemplate;
    private final GroceryItemEntityMapper mapper = new GroceryItemEntityMapper();

    public GroceryItemPersistenceAdapter(GroceryItemJpaRepository items, JdbcTemplate jdbcTemplate) {
        this.items = items;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<GroceryItem> findById(long id) {
        return items.findById(id).map(entity -> mapper.toDomain(entity, categoryName(entity.getCategoryId())));
    }

    @Override
    public boolean existsByCategoryIdAndNameKey(long categoryId, String nameKey) {
        return items.existsByCategoryIdAndNameKey(categoryId, nameKey);
    }

    @Override
    public boolean existsByCategoryIdAndNameKeyAndIdNot(long categoryId, String nameKey, long id) {
        return items.existsByCategoryIdAndNameKeyAndIdNot(categoryId, nameKey, id);
    }

    @Override
    public boolean existsActiveInCategory(long categoryId) {
        return items.existsByCategoryIdAndActiveTrue(categoryId);
    }

    @Override
    public GroceryItem save(GroceryItem item) {
        try {
            GroceryItemEntity saved;
            if (item.id() == null) {
                saved = items.saveAndFlush(mapper.newEntity(item));
            } else {
                GroceryItemEntity entity = items.findById(item.id()).orElseThrow(GroceryItemNotFoundException::new);
                mapper.copy(item, entity);
                saved = items.saveAndFlush(entity);
            }
            String categoryName = item.categoryName() == null ? categoryName(saved.getCategoryId()) : item.categoryName();
            return mapper.toDomain(saved, categoryName);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateGroceryItemNameException();
        }
    }

    @Override
    public GroceryItemPage find(GroceryItemQuery query) {
        Sort.Direction direction = query.direction() == GroceryItemQuery.Direction.ASC
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String property = query.sort() == GroceryItemQuery.Sort.NAME ? "name" : "updatedAt";
        Page<GroceryItemEntity> page = items.findAll(specification(query), PageRequest.of(
                query.page(),
                query.size(),
                Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"))));
        Map<Long, String> names = categoryNames(page.getContent().stream().map(GroceryItemEntity::getCategoryId).distinct().toList());
        List<GroceryItem> content = page.getContent().stream()
                .map(entity -> mapper.toDomain(entity, names.get(entity.getCategoryId())))
                .toList();
        return new GroceryItemPage(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    private Specification<GroceryItemEntity> specification(GroceryItemQuery query) {
        return (root, criteria, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.nameContains() != null && !query.nameContains().isEmpty()) {
                predicates.add(builder.like(root.get("nameKey"), likeContains(query.nameContains()), '\\'));
            }
            if (query.categoryId() != null) {
                predicates.add(builder.equal(root.get("categoryId"), query.categoryId()));
            }
            if (query.classification() != null) {
                predicates.add(builder.equal(root.get("classification"), query.classification().name()));
            }
            if (query.active() == GroceryItemQuery.ActiveFilter.ACTIVE) {
                predicates.add(builder.isTrue(root.get("active")));
            } else if (query.active() == GroceryItemQuery.ActiveFilter.INACTIVE) {
                predicates.add(builder.isFalse(root.get("active")));
            }
            if (predicates.isEmpty()) {
                return builder.conjunction();
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String categoryName(long categoryId) {
        List<String> names = jdbcTemplate.query(
                "SELECT name FROM grocery_categories WHERE id = ?",
                (rs, row) -> rs.getString("name"),
                categoryId);
        return names.isEmpty() ? null : names.getFirst();
    }

    private Map<Long, String> categoryNames(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", ids.stream().map(id -> "?").toList());
        return jdbcTemplate.query(
                "SELECT id, name FROM grocery_categories WHERE id IN (" + placeholders + ")",
                rs -> {
                    Map<Long, String> names = new HashMap<>();
                    while (rs.next()) {
                        names.put(rs.getLong("id"), rs.getString("name"));
                    }
                    return names;
                },
                ids.toArray());
    }

    private static String likeContains(String folded) {
        String escaped = folded.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
