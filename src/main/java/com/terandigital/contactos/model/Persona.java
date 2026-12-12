package com.terandigital.contactos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "persona", uniqueConstraints = @UniqueConstraint(
        name = "uk_persona_documento",
        columnNames = {"tipo_documento", "numero_documento"}))
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "tipo", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class Persona {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 20)
    private TipoDocumento tipoDocumento;

    @Column(name = "numero_documento", nullable = false, length = 20)
    private String numeroDocumento;

    @Column(name = "nombres", nullable = false, length = 100)
    private String nombres;

    @Column(name = "apellidos", nullable = false, length = 100)
    private String apellidos;

    @Column(name = "foto_path", nullable = false, length = 255)
    private String fotoPath;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    @Column(name = "archivado_en")
    private LocalDateTime archivadoEn;

    @OneToMany(mappedBy = "persona", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Telefono> telefonos = new ArrayList<>();

    @OneToMany(mappedBy = "persona", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Correo> correos = new ArrayList<>();

    protected Persona() {
    }

    protected Persona(String nombres, String apellidos, TipoDocumento tipoDocumento,
            String numeroDocumento, String fotoPath) {
        this.nombres = limpiar(nombres);
        this.apellidos = limpiar(apellidos);
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = limpiar(numeroDocumento);
        this.fotoPath = limpiar(fotoPath);
    }

    @PrePersist
    void prePersist() {
        LocalDateTime ahora = LocalDateTime.now();
        if (creadoEn == null) {
            creadoEn = ahora;
        }
        if (actualizadoEn == null) {
            actualizadoEn = ahora;
        }
    }

    @PreUpdate
    void preUpdate() {
        actualizadoEn = LocalDateTime.now();
    }

    @Transient
    public boolean isArchivado() {
        return archivadoEn != null;
    }

    @Transient
    public TipoContacto getTipoContacto() {
        if (this instanceof Cliente) {
            return TipoContacto.CLIENTE;
        }
        if (this instanceof Proveedor) {
            return TipoContacto.PROVEEDOR;
        }
        return null;
    }

    public void agregarTelefono(Telefono telefono) {
        telefonos.add(telefono);
        telefono.setPersona(this);
    }

    public void quitarTelefono(Telefono telefono) {
        telefonos.remove(telefono);
        telefono.setPersona(null);
    }

    public void agregarCorreo(Correo correo) {
        correos.add(correo);
        correo.setPersona(this);
    }

    public void quitarCorreo(Correo correo) {
        correos.remove(correo);
        correo.setPersona(null);
    }

    private static String limpiar(String valor) {
        return valor == null ? null : valor.trim();
    }

    public Long getId() {
        return id;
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
        this.numeroDocumento = limpiar(numeroDocumento);
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = limpiar(nombres);
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = limpiar(apellidos);
    }

    public String getFotoPath() {
        return fotoPath;
    }

    public void setFotoPath(String fotoPath) {
        this.fotoPath = limpiar(fotoPath);
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public LocalDateTime getArchivadoEn() {
        return archivadoEn;
    }

    public void setArchivadoEn(LocalDateTime archivadoEn) {
        this.archivadoEn = archivadoEn;
    }

    public List<Telefono> getTelefonos() {
        return telefonos;
    }

    public List<Correo> getCorreos() {
        return correos;
    }

    public String getNombreCompleto() {
        return (nombres == null ? "" : nombres) + " " + (apellidos == null ? "" : apellidos);
    }

    @Transient
    public String getPreferenciasCliente() {
        return this instanceof Cliente cliente ? cliente.getPreferencias() : null;
    }

    @Transient
    public String getEmpresaProveedor() {
        return this instanceof Proveedor proveedor ? proveedor.getEmpresa() : null;
    }

    @Transient
    public String getProductosProveedor() {
        return this instanceof Proveedor proveedor ? proveedor.getProductosServicios() : null;
    }

    @Transient
    public String getCreadoEnTexto() {
        return creadoEn == null ? "" : creadoEn.format(FORMATO_FECHA);
    }

    @Transient
    public String getActualizadoEnTexto() {
        return actualizadoEn == null ? "" : actualizadoEn.format(FORMATO_FECHA);
    }

    @Transient
    public String getArchivadoEnTexto() {
        return archivadoEn == null ? "" : archivadoEn.format(FORMATO_FECHA);
    }
}
