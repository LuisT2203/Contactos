package com.terandigital.contactos.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public class CorreoForm {

    @Email(message = "Ingresá un correo válido.")
    @Size(max = 254, message = "El correo no puede superar 254 caracteres.")
    private String direccion;

    public CorreoForm() {
    }

    public CorreoForm(String direccion) {
        this.direccion = direccion;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }
}
