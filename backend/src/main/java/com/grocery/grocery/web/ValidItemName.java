package com.grocery.grocery.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ItemNameValidator.class)
public @interface ValidItemName {

    String message() default "must be between 1 and 120 characters";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
