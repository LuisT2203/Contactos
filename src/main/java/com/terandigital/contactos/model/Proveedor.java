package com.terandigital.contactos.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "proveedor")
@DiscriminatorValue("PROVEEDOR")
@PrimaryKeyJoinColumn(name = "persona_id")
public class Proveedor extends Persona {

    @Column(name = "empresa", length = 120)
    private String empresa;

    @Column(name = "productos_servicios", length = 500)
    private String productosServicios;

    protected Proveedor() {
    }

    public Proveedor(String nombres, String apellidos, TipoDocumento tipoDocumento,
            String numeroDocumento, String fotoPath, String empresa, String productosServicios) {
        super(nombres, apellidos, tipoDocumento, numeroDocumento, fotoPath);
        this.empresa = empresa == null ? null : empresa.trim();
        this.productosServicios = productosServicios == null ? null : productosServicios.trim();
    }

    public String getEmpresa() {
        return empresa;
    }

    public void setEmpresa(String empresa) {
        this.empresa = empresa == null ? null : empresa.trim();
    }

    public String getProductosServicios() {
        return productosServicios;
    }

    public void setProductosServicios(String productosServicios) {
        this.productosServicios = productosServicios == null ? null : productosServicios.trim();
    }
}
