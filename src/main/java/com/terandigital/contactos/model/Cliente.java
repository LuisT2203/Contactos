package com.terandigital.contactos.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "cliente")
@DiscriminatorValue("CLIENTE")
@PrimaryKeyJoinColumn(name = "persona_id")
public class Cliente extends Persona {

    @Column(name = "preferencias", length = 500)
    private String preferencias;

    protected Cliente() {
    }

    public Cliente(String nombres, String apellidos, TipoDocumento tipoDocumento,
            String numeroDocumento, String fotoPath, String preferencias) {
        super(nombres, apellidos, tipoDocumento, numeroDocumento, fotoPath);
        this.preferencias = preferencias == null ? null : preferencias.trim();
    }

    public String getPreferencias() {
        return preferencias;
    }

    public void setPreferencias(String preferencias) {
        this.preferencias = preferencias == null ? null : preferencias.trim();
    }
}
