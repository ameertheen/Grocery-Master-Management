package com.grocery.category.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import com.grocery.category.domain.CategoryName;
import com.grocery.category.domain.InvalidCategoryNameException;

public class CategoryNameValidator implements ConstraintValidator<ValidCategoryName, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        try {
            CategoryName.parse(value);
            return true;
        } catch (InvalidCategoryNameException exception) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(exception.getMessage()).addConstraintViolation();
            return false;
        }
    }
}
