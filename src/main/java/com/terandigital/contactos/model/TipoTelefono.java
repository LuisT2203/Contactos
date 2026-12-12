package com.terandigital.contactos.model;

public enum TipoTelefono {

    CELULAR("Celular"),
    FIJO("Fijo");

    private final String etiqueta;

    TipoTelefono(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
