package com.grocery.grocery.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import com.grocery.grocery.domain.InvalidGroceryItemException;
import com.grocery.grocery.domain.ItemName;

public class ItemNameValidator implements ConstraintValidator<ValidItemName, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        try {
            ItemName.parse(value);
            return true;
        } catch (InvalidGroceryItemException exception) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(exception.getMessage()).addConstraintViolation();
            return false;
        }
    }
}
