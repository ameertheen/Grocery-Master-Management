package com.grocery.grocery.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import com.grocery.grocery.domain.InvalidGroceryItemException;
import com.grocery.grocery.domain.ItemClassification;

public class ItemClassificationValidator implements ConstraintValidator<ValidItemClassification, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        try {
            ItemClassification.parse(value);
            return true;
        } catch (InvalidGroceryItemException exception) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(exception.getMessage()).addConstraintViolation();
            return false;
        }
    }
}
