package com.grocery.category.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CategoryNameValidator.class)
public @interface ValidCategoryName {

    String message() default "must be between 1 and 80 characters";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
