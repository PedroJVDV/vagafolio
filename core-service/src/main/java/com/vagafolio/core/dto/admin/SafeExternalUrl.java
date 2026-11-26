package com.vagafolio.core.dto.admin;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = SafeExternalUrlValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SafeExternalUrl {
    String message() default "URL inválida: deve usar HTTPS e não pode apontar para endereços internos ou privados";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
