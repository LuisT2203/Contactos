package com.terandigital.contactos.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TelefonoPeruanoValidator implements ConstraintValidator<TelefonoPeruano, String> {

    @Override
    public boolean isValid(String numero, ConstraintValidatorContext context) {
        if (numero == null || numero.isBlank()) {
            return true;
        }
        return TelefonoValidator.esNumeroValido(numero);
    }
}
