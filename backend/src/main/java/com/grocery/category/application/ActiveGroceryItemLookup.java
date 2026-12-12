package com.grocery.category.application;

/**
 * OD-9. Inactive items do not count. The grocery master replaces the empty adapter later.
 */
public interface ActiveGroceryItemLookup {

    boolean hasActiveItems(long categoryId);
}
