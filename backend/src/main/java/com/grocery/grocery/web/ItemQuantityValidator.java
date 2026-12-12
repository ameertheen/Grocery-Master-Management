package com.grocery.grocery.web;

import java.math.BigDecimal;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import com.grocery.grocery.domain.InvalidGroceryItemException;
import com.grocery.grocery.domain.ItemQuantity;

public class ItemQuantityValidator implements ConstraintValidator<ValidItemQuantity, BigDecimal> {

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        try {
            ItemQuantity.parse(value);
            return true;
        } catch (InvalidGroceryItemException exception) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(exception.getMessage()).addConstraintViolation();
            return false;
        }
    }
}
