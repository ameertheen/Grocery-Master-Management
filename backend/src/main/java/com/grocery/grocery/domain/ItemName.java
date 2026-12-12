package com.grocery.grocery.domain;

import java.util.Locale;

/**
 * Same normalizer as categories: trim, collapse internal whitespace, then {@code toLowerCase(Locale.ROOT)}.
 * Display length is 1–120 characters.
 */
public final class ItemName {

    private static final int MAX_LENGTH = 120;

    private final String display;
    private final String key;

    private ItemName(String display, String key) {
        this.display = display;
        this.key = key;
    }

    public static ItemName parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidGroceryItemException("name", "must not be blank");
        }
        String display = raw.trim().replaceAll("\\s+", " ");
        if (display.isEmpty()) {
            throw new InvalidGroceryItemException("name", "must not be blank");
        }
        if (display.codePointCount(0, display.length()) > MAX_LENGTH) {
            throw new InvalidGroceryItemException("name", "must be at most 120 characters");
        }
        return new ItemName(display, display.toLowerCase(Locale.ROOT));
    }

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
