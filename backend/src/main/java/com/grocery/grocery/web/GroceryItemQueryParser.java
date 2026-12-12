package com.grocery.grocery.web;

import java.util.ArrayList;
import java.util.List;

import com.grocery.exception.RequestValidationException;
import com.grocery.grocery.domain.GroceryItemQuery;
import com.grocery.grocery.domain.InvalidGroceryItemException;
import com.grocery.grocery.domain.ItemClassification;
import com.grocery.grocery.domain.ItemName;
import com.grocery.response.ApiErrorResponse.FieldViolation;

public final class GroceryItemQueryParser {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private GroceryItemQueryParser() {
    }

    public static GroceryItemQuery parse(String q,
                                         Long categoryId,
                                         String classification,
                                         String active,
                                         Integer page,
                                         Integer size,
                                         String sort,
                                         String direction) {
        List<FieldViolation> fields = new ArrayList<>();
        ItemClassification parsedClassification = parseClassification(classification, fields);
        GroceryItemQuery.ActiveFilter activeFilter = parseActive(active, fields);
        int pageNumber = parsePage(page, fields);
        int pageSize = parseSize(size, fields);
        GroceryItemQuery.Sort sortField = parseSort(sort, fields);
        GroceryItemQuery.Direction sortDirection = parseDirection(direction, fields);
        if (!fields.isEmpty()) {
            throw new RequestValidationException(fields);
        }
        String folded = ItemName.foldSearch(q);
        return new GroceryItemQuery(
                folded.isEmpty() ? null : folded,
                categoryId,
                parsedClassification,
                activeFilter,
                pageNumber,
                pageSize,
                sortField,
                sortDirection);
    }

    private static ItemClassification parseClassification(String classification, List<FieldViolation> fields) {
        if (classification == null || classification.isBlank()) {
            return null;
        }
        try {
            return ItemClassification.parse(classification);
        } catch (InvalidGroceryItemException exception) {
            fields.add(new FieldViolation("classification", exception.getMessage()));
            return null;
        }
    }

    private static GroceryItemQuery.ActiveFilter parseActive(String active, List<FieldViolation> fields) {
        if (active == null || active.isBlank()) {
            return GroceryItemQuery.ActiveFilter.ACTIVE;
        }
        return switch (active) {
            case "true" -> GroceryItemQuery.ActiveFilter.ACTIVE;
            case "false" -> GroceryItemQuery.ActiveFilter.INACTIVE;
            case "all" -> GroceryItemQuery.ActiveFilter.ALL;
            default -> {
                fields.add(new FieldViolation("active", "must be true, false, or all"));
                yield GroceryItemQuery.ActiveFilter.ACTIVE;
            }
        };
    }

    private static int parsePage(Integer page, List<FieldViolation> fields) {
        if (page == null) {
            return DEFAULT_PAGE;
        }
        if (page < 0) {
            fields.add(new FieldViolation("page", "must be zero or greater"));
            return DEFAULT_PAGE;
        }
        return page;
    }

    private static int parseSize(Integer size, List<FieldViolation> fields) {
        if (size == null) {
            return DEFAULT_SIZE;
        }
        if (size < 1 || size > MAX_SIZE) {
            fields.add(new FieldViolation("size", "must be between 1 and 100"));
            return DEFAULT_SIZE;
        }
        return size;
    }

    private static GroceryItemQuery.Sort parseSort(String sort, List<FieldViolation> fields) {
        if (sort == null || sort.isBlank()) {
            return GroceryItemQuery.Sort.NAME;
        }
        return switch (sort) {
            case "name" -> GroceryItemQuery.Sort.NAME;
            case "updatedAt" -> GroceryItemQuery.Sort.UPDATED_AT;
            default -> {
                fields.add(new FieldViolation("sort", "must be name or updatedAt"));
                yield GroceryItemQuery.Sort.NAME;
            }
        };
    }

    private static GroceryItemQuery.Direction parseDirection(String direction, List<FieldViolation> fields) {
        if (direction == null || direction.isBlank()) {
            return GroceryItemQuery.Direction.ASC;
        }
        return switch (direction) {
            case "asc" -> GroceryItemQuery.Direction.ASC;
            case "desc" -> GroceryItemQuery.Direction.DESC;
            default -> {
                fields.add(new FieldViolation("direction", "must be asc or desc"));
                yield GroceryItemQuery.Direction.ASC;
            }
        };
    }
}
