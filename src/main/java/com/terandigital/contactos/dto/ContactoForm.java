package com.terandigital.contactos.dto;

import java.util.ArrayList;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.terandigital.contactos.model.TipoContacto;
import com.terandigital.contactos.model.TipoDocumento;
import com.terandigital.contactos.validation.AtLeastOneContactMethod;
import com.terandigital.contactos.validation.DocumentoValido;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@DocumentoValido
@AtLeastOneContactMethod
public class ContactoForm {

    private static final int FILAS_CONTACTO = 10;

    @NotNull(message = "Elegí el tipo de contacto.")
    private TipoContacto tipoContacto = TipoContacto.CLIENTE;

    @NotBlank(message = "Los nombres son obligatorios.")
    @Size(max = 100, message = "Los nombres no pueden superar 100 caracteres.")
    @Pattern(regexp = "^[\\p{L} .'\\-]*$", message = "Usá solo letras, espacios, apóstrofes, guiones o puntos.")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios.")
    @Size(max = 100, message = "Los apellidos no pueden superar 100 caracteres.")
    @Pattern(regexp = "^[\\p{L} .'\\-]*$", message = "Usá solo letras, espacios, apóstrofes, guiones o puntos.")
    private String apellidos;

    @NotNull(message = "Elegí el tipo de documento.")
    private TipoDocumento tipoDocumento = TipoDocumento.DNI;

    @NotBlank(message = "El número de documento es obligatorio.")
    @Size(max = 20, message = "El documento no puede superar 20 caracteres.")
    private String numeroDocumento;

    private MultipartFile foto;

    private String fotoActual;

    @Valid
    private List<TelefonoForm> telefonos = new ArrayList<>();

    @Valid
    private List<CorreoForm> correos = new ArrayList<>();

    @Size(max = 500, message = "Las preferencias no pueden superar 500 caracteres.")
    private String preferencias;

    @Size(max = 120, message = "La empresa no puede superar 120 caracteres.")
    private String empresa;

    @Size(max = 500, message = "Los productos y servicios no pueden superar 500 caracteres.")
    private String productosServicios;

    public ContactoForm() {
        for (int i = 0; i < FILAS_CONTACTO; i++) {
            telefonos.add(new TelefonoForm());
            correos.add(new CorreoForm());
        }
    }

    public TipoContacto getTipoContacto() {
        return tipoContacto;
    }

    public void setTipoContacto(TipoContacto tipoContacto) {
        this.tipoContacto = tipoContacto;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(TipoDocumento tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public MultipartFile getFoto() {
        return foto;
    }

    public void setFoto(MultipartFile foto) {
        this.foto = foto;
    }

    public String getFotoActual() {
        return fotoActual;
    }

    public void setFotoActual(String fotoActual) {
        this.fotoActual = fotoActual;
    }

    public List<TelefonoForm> getTelefonos() {
        return telefonos;
    }

    public void setTelefonos(List<TelefonoForm> telefonos) {
        this.telefonos = telefonos;
    }

    public List<CorreoForm> getCorreos() {
        return correos;
    }

    public void setCorreos(List<CorreoForm> correos) {
        this.correos = correos;
    }

    public String getPreferencias() {
        return preferencias;
    }

    public void setPreferencias(String preferencias) {
        this.preferencias = preferencias;
    }

    public String getEmpresa() {
        return empresa;
    }

    public void setEmpresa(String empresa) {
        this.empresa = empresa;
    }

    public String getProductosServicios() {
        return productosServicios;
    }

    public void setProductosServicios(String productosServicios) {
        this.productosServicios = productosServicios;
    }
}
