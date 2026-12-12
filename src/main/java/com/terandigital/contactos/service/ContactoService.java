package com.terandigital.contactos.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.hibernate.Hibernate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.terandigital.contactos.dto.ContactoForm;
import com.terandigital.contactos.dto.CorreoForm;
import com.terandigital.contactos.dto.TelefonoForm;
import com.terandigital.contactos.exception.ReglaNegocioException;
import com.terandigital.contactos.model.Cliente;
import com.terandigital.contactos.model.Correo;
import com.terandigital.contactos.model.Persona;
import com.terandigital.contactos.model.Proveedor;
import com.terandigital.contactos.model.Telefono;
import com.terandigital.contactos.model.TipoContacto;
import com.terandigital.contactos.repository.CorreoRepository;
import com.terandigital.contactos.repository.PersonaRepository;
import com.terandigital.contactos.validation.DocumentoValidator;
import com.terandigital.contactos.validation.TelefonoValidator;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

@Service
@Transactional(readOnly = true)
public class ContactoService {

    private static final int TAMANIO_PAGINA = 10;
    private static final int FILAS_FORMULARIO = 10;

    private final PersonaRepository personaRepository;
    private final CorreoRepository correoRepository;
    private final FotoStorageService fotoStorageService;

    public ContactoService(PersonaRepository personaRepository, CorreoRepository correoRepository,
            FotoStorageService fotoStorageService) {
        this.personaRepository = personaRepository;
        this.correoRepository = correoRepository;
        this.fotoStorageService = fotoStorageService;
    }

    public Page<Persona> buscar(String q, TipoContacto tipo, boolean archivados, int pagina) {
        Pageable pageable = PageRequest.of(
                Math.max(pagina, 0),
                TAMANIO_PAGINA,
                Sort.by("apellidos").ascending().and(Sort.by("nombres").ascending()));

        Page<Persona> resultado = personaRepository.findAll(filtro(q, tipo, archivados), pageable);
        resultado.getContent().forEach(this::inicializarColecciones);
        return resultado;
    }

    public Persona obtener(Long id) {
        Persona persona = personaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Contacto no encontrado"));
        inicializarColecciones(persona);
        return persona;
    }

    @Transactional
    public Persona crear(ContactoForm form) {
        if (form.getTipoContacto() == null) {
            throw new ReglaNegocioException("Elegí el tipo de contacto.");
        }
        normalizar(form);
        validarDocumento(form, null);
        validarCorreos(form, null);
        validarTelefonos(form);
        validarMedioContacto(form);

        if (form.getFoto() == null || form.getFoto().isEmpty()) {
            throw new ReglaNegocioException("La foto es obligatoria.");
        }

        String foto = fotoStorageService.guardar(form.getFoto());
        try {
            Persona persona = switch (form.getTipoContacto()) {
                case CLIENTE -> new Cliente(form.getNombres(), form.getApellidos(),
                        form.getTipoDocumento(), form.getNumeroDocumento(), foto,
                        form.getPreferencias());
                case PROVEEDOR -> new Proveedor(form.getNombres(), form.getApellidos(),
                        form.getTipoDocumento(), form.getNumeroDocumento(), foto,
                        form.getEmpresa(), form.getProductosServicios());
            };
            agregarMedios(persona, form);
            return personaRepository.saveAndFlush(persona);
        } catch (DataIntegrityViolationException e) {
            fotoStorageService.eliminar(foto);
            throw new ReglaNegocioException("No pudimos guardar el contacto. Revisá el documento o el correo.");
        } catch (RuntimeException e) {
            fotoStorageService.eliminar(foto);
            throw e;
        }
    }

    @Transactional
    public Persona editar(Long id, ContactoForm form) {
        Persona persona = personaRepository.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("Contacto no encontrado."));
        if (persona.isArchivado()) {
            throw new ReglaNegocioException("El contacto está archivado. Restauralo para editarlo.");
        }
        if (form.getTipoContacto() == null || persona.getTipoContacto() != form.getTipoContacto()) {
            throw new ReglaNegocioException("No se puede cambiar el tipo de contacto.");
        }

        normalizar(form);
        validarDocumento(form, id);
        validarCorreos(form, id);
        validarTelefonos(form);
        validarMedioContacto(form);

        String fotoAnterior = persona.getFotoPath();
        String fotoNueva = null;
        if (form.getFoto() != null && !form.getFoto().isEmpty()) {
            fotoNueva = fotoStorageService.guardar(form.getFoto());
        }

        persona.setNombres(form.getNombres());
        persona.setApellidos(form.getApellidos());
        persona.setTipoDocumento(form.getTipoDocumento());
        persona.setNumeroDocumento(form.getNumeroDocumento());
        if (fotoNueva != null) {
            persona.setFotoPath(fotoNueva);
        }

        if (persona instanceof Cliente cliente) {
            cliente.setPreferencias(form.getPreferencias());
        } else if (persona instanceof Proveedor proveedor) {
            proveedor.setEmpresa(form.getEmpresa());
            proveedor.setProductosServicios(form.getProductosServicios());
        }

        persona.getTelefonos().clear();
        persona.getCorreos().clear();
        personaRepository.flush();
        agregarMedios(persona, form);

        try {
            Persona guardada = personaRepository.saveAndFlush(persona);
            if (fotoNueva != null) {
                fotoStorageService.eliminar(fotoAnterior);
            }
            return guardada;
        } catch (DataIntegrityViolationException e) {
            if (fotoNueva != null) {
                fotoStorageService.eliminar(fotoNueva);
            }
            throw new ReglaNegocioException("No pudimos actualizar el contacto. Revisá el documento o el correo.");
        }
    }

    public ContactoForm formularioEdicion(Persona persona) {
        ContactoForm form = new ContactoForm();
        form.setTipoContacto(persona.getTipoContacto());
        form.setNombres(persona.getNombres());
        form.setApellidos(persona.getApellidos());
        form.setTipoDocumento(persona.getTipoDocumento());
        form.setNumeroDocumento(persona.getNumeroDocumento());
        form.setFotoActual(persona.getFotoPath());

        for (int i = 0; i < persona.getTelefonos().size() && i < FILAS_FORMULARIO; i++) {
            Telefono telefono = persona.getTelefonos().get(i);
            form.getTelefonos().get(i).setTipo(telefono.getTipo());
            form.getTelefonos().get(i).setNumero(telefono.getNumero());
        }
        for (int i = 0; i < persona.getCorreos().size() && i < FILAS_FORMULARIO; i++) {
            form.getCorreos().get(i).setDireccion(persona.getCorreos().get(i).getDireccion());
        }

        if (persona instanceof Cliente cliente) {
            form.setPreferencias(cliente.getPreferencias());
        } else if (persona instanceof Proveedor proveedor) {
            form.setEmpresa(proveedor.getEmpresa());
            form.setProductosServicios(proveedor.getProductosServicios());
        }
        return form;
    }

    @Transactional
    public void archivar(Long id) {
        Persona persona = personaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Contacto no encontrado"));
        if (persona.isArchivado()) {
            return;
        }
        persona.setArchivadoEn(LocalDateTime.now());
        personaRepository.save(persona);
    }

    @Transactional
    public void restaurar(Long id) {
        Persona persona = personaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Contacto no encontrado"));
        if (!persona.isArchivado()) {
            return;
        }
        persona.setArchivadoEn(null);
        personaRepository.save(persona);
    }

    private void normalizar(ContactoForm form) {
        form.setNombres(limpiar(form.getNombres()));
        form.setApellidos(limpiar(form.getApellidos()));
        form.setNumeroDocumento(DocumentoValidator.normalizar(
                form.getTipoDocumento(), form.getNumeroDocumento()));
        form.setPreferencias(limpiar(form.getPreferencias()));
        form.setEmpresa(limpiar(form.getEmpresa()));
        form.setProductosServicios(limpiar(form.getProductosServicios()));

        if (form.getTelefonos() != null) {
            for (TelefonoForm telefono : form.getTelefonos()) {
                if (telefono != null && telefono.getNumero() != null
                        && !telefono.getNumero().isBlank()) {
                    telefono.setNumero(TelefonoValidator.normalizar(telefono.getNumero()));
                }
            }
        }
        if (form.getCorreos() != null) {
            for (CorreoForm correo : form.getCorreos()) {
                if (correo != null && correo.getDireccion() != null
                        && !correo.getDireccion().isBlank()) {
                    correo.setDireccion(correo.getDireccion().trim().toLowerCase(Locale.ROOT));
                }
            }
        }
    }

    private void validarDocumento(ContactoForm form, Long id) {
        if (form.getTipoDocumento() == null) {
            throw new ReglaNegocioException("Elegí el tipo de documento.");
        }
        if (!DocumentoValidator.esValido(form.getTipoDocumento(), form.getNumeroDocumento())) {
            throw new ReglaNegocioException(DocumentoValidator.mensaje(form.getTipoDocumento()));
        }
        boolean existe = id == null
                ? personaRepository.existsByTipoDocumentoAndNumeroDocumento(
                        form.getTipoDocumento(), form.getNumeroDocumento())
                : personaRepository.existsByTipoDocumentoAndNumeroDocumentoAndIdNot(
                        form.getTipoDocumento(), form.getNumeroDocumento(), id);
        if (existe) {
            throw new ReglaNegocioException(
                    "Ya existe un contacto con ese documento. Si está archivado, restauralo.");
        }
    }

    private void validarCorreos(ContactoForm form, Long id) {
        Set<String> vistos = new HashSet<>();
        if (form.getCorreos() == null) {
            return;
        }
        for (CorreoForm correo : form.getCorreos()) {
            if (correo == null || correo.getDireccion() == null || correo.getDireccion().isBlank()) {
                continue;
            }
            String direccion = correo.getDireccion();
            if (!vistos.add(direccion)) {
                throw new ReglaNegocioException("No repitas el mismo correo.");
            }
            boolean existe = id == null
                    ? correoRepository.existsByDireccionIgnoreCase(direccion)
                    : correoRepository.existsByDireccionIgnoreCaseAndPersonaIdNot(direccion, id);
            if (existe) {
                throw new ReglaNegocioException("Ese correo ya está asignado a otro contacto.");
            }
        }
    }

    private void validarTelefonos(ContactoForm form) {
        Set<String> vistos = new HashSet<>();
        if (form.getTelefonos() == null) {
            return;
        }
        for (TelefonoForm telefono : form.getTelefonos()) {
            if (telefono == null || telefono.getNumero() == null || telefono.getNumero().isBlank()) {
                continue;
            }
            if (telefono.getTipo() == null) {
                throw new ReglaNegocioException("Elegí el tipo de teléfono.");
            }
            if (!TelefonoValidator.esValido(telefono.getTipo(), telefono.getNumero())) {
                throw new ReglaNegocioException(TelefonoValidator.mensaje(telefono.getTipo()));
            }
            if (!vistos.add(telefono.getNumero())) {
                throw new ReglaNegocioException("No repitas el mismo teléfono.");
            }
        }
    }

    private void validarMedioContacto(ContactoForm form) {
        boolean telefono = form.getTelefonos() != null && form.getTelefonos().stream()
                .filter(t -> t != null)
                .map(TelefonoForm::getNumero)
                .anyMatch(n -> n != null && !n.isBlank());
        boolean correo = form.getCorreos() != null && form.getCorreos().stream()
                .filter(c -> c != null)
                .map(CorreoForm::getDireccion)
                .anyMatch(c -> c != null && !c.isBlank());
        if (!telefono && !correo) {
            throw new ReglaNegocioException("Agregá al menos un teléfono o un correo.");
        }
    }

    private void agregarMedios(Persona persona, ContactoForm form) {
        if (form.getTelefonos() != null) {
            form.getTelefonos().stream()
                    .filter(t -> t != null && t.getNumero() != null && !t.getNumero().isBlank())
                    .forEach(t -> persona.agregarTelefono(new Telefono(t.getNumero(), t.getTipo())));
        }
        if (form.getCorreos() != null) {
            form.getCorreos().stream()
                    .filter(c -> c != null && c.getDireccion() != null && !c.getDireccion().isBlank())
                    .forEach(c -> persona.agregarCorreo(new Correo(c.getDireccion())));
        }
    }

    private void inicializarColecciones(Persona persona) {
        Hibernate.initialize(persona.getTelefonos());
        Hibernate.initialize(persona.getCorreos());
    }

    private Specification<Persona> filtro(String q, TipoContacto tipo, boolean archivados) {
        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();

            predicados.add(archivados
                    ? cb.isNotNull(root.get("archivadoEn"))
                    : cb.isNull(root.get("archivadoEn")));

            if (tipo == TipoContacto.CLIENTE) {
                predicados.add(cb.equal(root.type(), Cliente.class));
            } else if (tipo == TipoContacto.PROVEEDOR) {
                predicados.add(cb.equal(root.type(), Proveedor.class));
            }

            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";

                Subquery<Long> telefono = query.subquery(Long.class);
                Root<Telefono> tel = telefono.from(Telefono.class);
                telefono.select(tel.get("id")).where(
                        cb.equal(tel.get("persona"), root),
                        cb.like(cb.lower(tel.get("numero")), like));

                Subquery<Long> correo = query.subquery(Long.class);
                Root<Correo> cor = correo.from(Correo.class);
                correo.select(cor.get("id")).where(
                        cb.equal(cor.get("persona"), root),
                        cb.like(cb.lower(cor.get("direccion")), like));

                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("nombres")), like),
                        cb.like(cb.lower(root.get("apellidos")), like),
                        cb.like(cb.lower(root.get("numeroDocumento")), like),
                        cb.exists(telefono),
                        cb.exists(correo)));
            }

            return cb.and(predicados.toArray(new Predicate[0]));
        };
    }

    private static String limpiar(String valor) {
        return valor == null ? null : valor.trim();
    }
}
