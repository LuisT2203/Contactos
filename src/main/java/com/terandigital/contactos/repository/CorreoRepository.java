package com.terandigital.contactos.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.terandigital.contactos.model.Correo;

public interface CorreoRepository extends JpaRepository<Correo, Long> {

    boolean existsByDireccionIgnoreCase(String direccion);
}
