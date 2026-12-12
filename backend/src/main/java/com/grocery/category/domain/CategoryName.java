package com.grocery.category.domain;

import java.util.Locale;

/**
 * Display name plus the unique {@code name_key}: trim, collapse internal whitespace, then {@code toLowerCase(Locale.ROOT)}.
 */
public final class CategoryName {

    private static final int MAX_LENGTH = 80;

    private final String display;
    private final String key;

    private CategoryName(String display, String key) {
        this.display = display;
        this.key = key;
    }

    public static CategoryName parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidCategoryNameException("must not be blank");
        }
        String display = raw.trim().replaceAll("\\s+", " ");
        if (display.isEmpty()) {
            throw new InvalidCategoryNameException("must not be blank");
        }
        if (display.codePointCount(0, display.length()) > MAX_LENGTH) {
            throw new InvalidCategoryNameException("must be at most 80 characters");
        }
        return new CategoryName(display, display.toLowerCase(Locale.ROOT));
    }

    /**
     * Fold a search fragment the same way as {@code name_key}. Blank input becomes an empty string.
     */
    public static String foldSearch(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return raw.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public String display() {
        return display;
    }

    public String key() {
        return key;
    }
}
