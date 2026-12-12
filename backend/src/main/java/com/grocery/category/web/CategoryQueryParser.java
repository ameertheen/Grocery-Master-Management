package com.grocery.category.web;

import java.util.ArrayList;
import java.util.List;

import com.grocery.category.domain.CategoryName;
import com.grocery.category.domain.CategoryQuery;
import com.grocery.exception.RequestValidationException;
import com.grocery.response.ApiErrorResponse.FieldViolation;

public final class CategoryQueryParser {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private CategoryQueryParser() {
    }

    public static CategoryQuery parse(String q, String active, Integer page, Integer size, String sort, String direction) {
        List<FieldViolation> fields = new ArrayList<>();
        CategoryQuery.ActiveFilter activeFilter = parseActive(active, fields);
        int pageNumber = parsePage(page, fields);
        int pageSize = parseSize(size, fields);
        CategoryQuery.Sort sortField = parseSort(sort, fields);
        CategoryQuery.Direction sortDirection = parseDirection(direction, fields);
        if (!fields.isEmpty()) {
            throw new RequestValidationException(fields);
        }
        String folded = CategoryName.foldSearch(q);
        return new CategoryQuery(
                folded.isEmpty() ? null : folded,
                activeFilter,
                pageNumber,
                pageSize,
                sortField,
                sortDirection);
    }

    private static CategoryQuery.ActiveFilter parseActive(String active, List<FieldViolation> fields) {
        if (active == null || active.isBlank()) {
            return CategoryQuery.ActiveFilter.ACTIVE;
        }
        return switch (active) {
            case "true" -> CategoryQuery.ActiveFilter.ACTIVE;
            case "false" -> CategoryQuery.ActiveFilter.INACTIVE;
            case "all" -> CategoryQuery.ActiveFilter.ALL;
            default -> {
                fields.add(new FieldViolation("active", "must be true, false, or all"));
                yield CategoryQuery.ActiveFilter.ACTIVE;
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

    private static CategoryQuery.Sort parseSort(String sort, List<FieldViolation> fields) {
        if (sort == null || sort.isBlank()) {
            return CategoryQuery.Sort.NAME;
        }
        return switch (sort) {
            case "name" -> CategoryQuery.Sort.NAME;
            case "updatedAt" -> CategoryQuery.Sort.UPDATED_AT;
            default -> {
                fields.add(new FieldViolation("sort", "must be name or updatedAt"));
                yield CategoryQuery.Sort.NAME;
            }
        };
    }

    private static CategoryQuery.Direction parseDirection(String direction, List<FieldViolation> fields) {
        if (direction == null || direction.isBlank()) {
            return CategoryQuery.Direction.ASC;
        }
        return switch (direction) {
            case "asc" -> CategoryQuery.Direction.ASC;
            case "desc" -> CategoryQuery.Direction.DESC;
            default -> {
                fields.add(new FieldViolation("direction", "must be asc or desc"));
                yield CategoryQuery.Direction.ASC;
            }
        };
    }
}
