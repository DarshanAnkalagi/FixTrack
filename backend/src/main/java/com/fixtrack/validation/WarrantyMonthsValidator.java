package com.fixtrack.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validator for {@link ValidWarrantyMonths}.
 */
public class WarrantyMonthsValidator implements ConstraintValidator<ValidWarrantyMonths, Integer> {

    public static final int MIN_MONTHS = 0;
    public static final int MAX_MONTHS = 600;

    @Override
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        if (value == null) {
            return false;
        }
        return value >= MIN_MONTHS && value <= MAX_MONTHS;
    }
}
