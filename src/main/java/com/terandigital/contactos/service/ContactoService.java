package com.terandigital.contactos.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.terandigital.contactos.model.Cliente;
import com.terandigital.contactos.model.Correo;
import com.terandigital.contactos.model.Persona;
import com.terandigital.contactos.model.Proveedor;
import com.terandigital.contactos.model.Telefono;
import com.terandigital.contactos.model.TipoContacto;
import com.terandigital.contactos.repository.PersonaRepository;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

@Service
@Transactional(readOnly = true)
public class ContactoService {

    private static final int TAMANIO_PAGINA = 10;

    private final PersonaRepository personaRepository;

    public ContactoService(PersonaRepository personaRepository) {
        this.personaRepository = personaRepository;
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
}
