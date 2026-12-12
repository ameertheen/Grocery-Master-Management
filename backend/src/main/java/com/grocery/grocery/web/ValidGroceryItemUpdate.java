package com.grocery.grocery.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = GroceryItemUpdateValidator.class)
public @interface ValidGroceryItemUpdate {

    String message() default "must include at least one field";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
