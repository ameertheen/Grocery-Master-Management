package com.grocery.grocery.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import com.grocery.grocery.domain.InvalidGroceryItemException;
import com.grocery.grocery.domain.ItemUnit;

public class ItemUnitValidator implements ConstraintValidator<ValidItemUnit, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        try {
            ItemUnit.parse(value);
            return true;
        } catch (InvalidGroceryItemException exception) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(exception.getMessage()).addConstraintViolation();
            return false;
        }
    }
}
