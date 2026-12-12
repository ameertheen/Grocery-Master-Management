package com.grocery.grocery.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ItemUnitValidator.class)
public @interface ValidItemUnit {

    String message() default "must be one of pcs, kg, g, l, ml, pack";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
