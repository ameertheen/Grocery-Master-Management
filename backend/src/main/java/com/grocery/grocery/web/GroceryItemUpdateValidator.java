package com.grocery.grocery.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class GroceryItemUpdateValidator implements ConstraintValidator<ValidGroceryItemUpdate, UpdateGroceryItemRequest> {

    @Override
    public boolean isValid(UpdateGroceryItemRequest value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value.categoryId() != null
                || value.name() != null
                || value.classification() != null
                || value.defaultQuantity() != null
                || value.unit() != null;
    }
}
