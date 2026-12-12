package com.terandigital.contactos.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.terandigital.contactos.model.Cliente;
import com.terandigital.contactos.model.Correo;
import com.terandigital.contactos.model.Persona;
import com.terandigital.contactos.model.Telefono;
import com.terandigital.contactos.model.TipoDocumento;
import com.terandigital.contactos.model.TipoTelefono;

@DataJpaTest
@ActiveProfiles("test")
class PersonaRepositoryTest {

    @Autowired
    private PersonaRepository personaRepository;

    @Test
    void deberiaGuardarClienteConTelefonosYCorreos() {
        Cliente cliente = new Cliente("Ana", "Pérez", TipoDocumento.DNI,
                "70000099", "test.jpg", "Prefiere contacto por correo.");
        cliente.agregarTelefono(new Telefono("900000099", TipoTelefono.CELULAR));
        cliente.agregarCorreo(new Correo("ana.perez@demo.local"));

        Persona guardada = personaRepository.saveAndFlush(cliente);
        Persona encontrada = personaRepository.findById(guardada.getId()).orElseThrow();

        assertThat(encontrada.getNombreCompleto()).isEqualTo("Ana Pérez");
        assertThat(encontrada.getTelefonos()).hasSize(1);
        assertThat(encontrada.getCorreos()).hasSize(1);
        assertThat(encontrada.getTipoContacto().getEtiqueta()).isEqualTo("Cliente");
    }

    @Test
    void deberiaRechazarDocumentoDuplicado() {
        Cliente primero = new Cliente("Ana", "Pérez", TipoDocumento.DNI,
                "70000098", "a.jpg", null);
        personaRepository.saveAndFlush(primero);

        Cliente duplicado = new Cliente("Otra", "Persona", TipoDocumento.DNI,
                "70000098", "b.jpg", null);

        assertThatThrownBy(() -> personaRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deberiaRechazarCorreoDuplicadoGlobalmente() {
        Cliente primero = new Cliente("Ana", "Pérez", TipoDocumento.DNI,
                "70000097", "a.jpg", null);
        primero.agregarCorreo(new Correo("compartido@demo.local"));
        personaRepository.saveAndFlush(primero);

        Cliente segundo = new Cliente("Otra", "Persona", TipoDocumento.DNI,
                "70000096", "b.jpg", null);
        segundo.agregarCorreo(new Correo("compartido@demo.local"));

        assertThatThrownBy(() -> personaRepository.saveAndFlush(segundo))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
