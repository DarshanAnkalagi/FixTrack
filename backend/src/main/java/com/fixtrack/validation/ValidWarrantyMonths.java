package com.fixtrack.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom Bean Validation annotation ensuring warranty months are between 0 and 600 (50 years).
 */
@Documented
@Constraint(validatedBy = WarrantyMonthsValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidWarrantyMonths {
    String message() default "warrantyMonths must be between 0 and 600";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
