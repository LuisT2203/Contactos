package com.terandigital.contactos.model;

public enum TipoDocumento {

    DNI("DNI"),
    CE("CE"),
    PASAPORTE("Pasaporte"),
    DOCUMENTO_UNICO("Documento único");

    private final String etiqueta;

    TipoDocumento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
