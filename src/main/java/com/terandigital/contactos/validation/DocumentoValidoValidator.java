package com.terandigital.contactos.validation;

import com.terandigital.contactos.dto.ContactoForm;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DocumentoValidoValidator implements ConstraintValidator<DocumentoValido, ContactoForm> {

    @Override
    public boolean isValid(ContactoForm form, ConstraintValidatorContext context) {
        if (form == null || form.getTipoDocumento() == null
                || form.getNumeroDocumento() == null || form.getNumeroDocumento().isBlank()) {
            return true;
        }
        if (DocumentoValidator.esValido(form.getTipoDocumento(), form.getNumeroDocumento())) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(
                        DocumentoValidator.mensaje(form.getTipoDocumento()))
                .addPropertyNode("numeroDocumento")
                .addConstraintViolation();
        return false;
    }
}
