package com.terandigital.contactos.validation;

import com.terandigital.contactos.dto.ContactoForm;
import com.terandigital.contactos.dto.CorreoForm;
import com.terandigital.contactos.dto.TelefonoForm;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AtLeastOneContactMethodValidator
        implements ConstraintValidator<AtLeastOneContactMethod, ContactoForm> {

    @Override
    public boolean isValid(ContactoForm form, ConstraintValidatorContext context) {
        if (form == null) {
            return true;
        }
        boolean telefono = form.getTelefonos() != null && form.getTelefonos().stream()
                .filter(t -> t != null)
                .map(TelefonoForm::getNumero)
                .anyMatch(n -> n != null && !n.isBlank());
        boolean correo = form.getCorreos() != null && form.getCorreos().stream()
                .filter(c -> c != null)
                .map(CorreoForm::getDireccion)
                .anyMatch(c -> c != null && !c.isBlank());
        return telefono || correo;
    }
}
