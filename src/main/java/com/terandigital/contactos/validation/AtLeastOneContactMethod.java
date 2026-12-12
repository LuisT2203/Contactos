package com.terandigital.contactos.validation;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Target(TYPE)
@Retention(RUNTIME)
@Constraint(validatedBy = AtLeastOneContactMethodValidator.class)
@Documented
public @interface AtLeastOneContactMethod {

    String message() default "Agregá al menos un teléfono o un correo.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
