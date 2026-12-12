package com.terandigital.contactos.model;

public enum TipoContacto {

    CLIENTE("Cliente"),
    PROVEEDOR("Proveedor");

    private final String etiqueta;

    TipoContacto(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
