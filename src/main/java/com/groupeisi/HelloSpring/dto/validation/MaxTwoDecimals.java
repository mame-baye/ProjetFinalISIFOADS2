package com.groupeisi.HelloSpring.dto.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Refuse toute valeur ayant plus de deux decimales, y compris 1.230 (aucun arrondi). */
@Documented
@Constraint(validatedBy = MaxTwoDecimalsValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxTwoDecimals {

    String message() default "Le prix ne doit pas avoir plus de deux chiffres apres la virgule";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
