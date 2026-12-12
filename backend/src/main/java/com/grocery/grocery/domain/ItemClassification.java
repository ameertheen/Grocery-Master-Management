package com.grocery.grocery.domain;

public enum ItemClassification {
    ESSENTIAL,
    OPTIONAL,
    CONDITIONAL;

    public static ItemClassification parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidGroceryItemException("classification", "must not be blank");
        }
        for (ItemClassification classification : values()) {
            if (classification.name().equals(raw)) {
                return classification;
            }
        }
        throw new InvalidGroceryItemException("classification", "must be ESSENTIAL, OPTIONAL, or CONDITIONAL");
    }
}
