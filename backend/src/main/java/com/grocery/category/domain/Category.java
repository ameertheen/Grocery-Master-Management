package com.grocery.category.domain;

import java.time.Instant;
import java.util.Objects;

public record Category(
        Long id,
        String name,
        String nameKey,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public Category {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(nameKey, "nameKey");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static Category create(CategoryName name, Instant now) {
        return new Category(null, name.display(), name.key(), true, now, now);
    }

    public Category rename(CategoryName name, Instant now) {
        return new Category(id, name.display(), name.key(), active, createdAt, now);
    }

    public Category deactivate(Instant now) {
        if (!active) {
            return this;
        }
        return new Category(id, name, nameKey, false, createdAt, now);
    }

    public Category activate(Instant now) {
        if (active) {
            return this;
        }
        return new Category(id, name, nameKey, true, createdAt, now);
    }
}
