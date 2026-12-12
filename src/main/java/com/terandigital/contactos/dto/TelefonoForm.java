package com.terandigital.contactos.dto;

import com.terandigital.contactos.model.TipoTelefono;
import com.terandigital.contactos.validation.TelefonoPeruano;

import jakarta.validation.constraints.NotNull;

public class TelefonoForm {

    @NotNull(message = "Elegí el tipo de teléfono.")
    private TipoTelefono tipo = TipoTelefono.CELULAR;

    @TelefonoPeruano
    private String numero;

    public TelefonoForm() {
    }

    public TelefonoForm(TipoTelefono tipo, String numero) {
        this.tipo = tipo;
        this.numero = numero;
    }

    public TipoTelefono getTipo() {
        return tipo;
    }

    public void setTipo(TipoTelefono tipo) {
        this.tipo = tipo;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }
}
