package com.groupeisi.HelloSpring.dto.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.math.BigDecimal;

public class MaxTwoDecimalsValidator implements ConstraintValidator<MaxTwoDecimals, BigDecimal> {

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        // L'echelle (scale) est celle du JSON recu : 1.230 a une echelle de 3 et est donc refuse.
        return value == null || value.scale() <= 2;
    }
}
