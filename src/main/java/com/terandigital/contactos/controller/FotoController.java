package com.terandigital.contactos.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.terandigital.contactos.model.Persona;
import com.terandigital.contactos.service.ContactoService;

@Controller
public class FotoController {

    private final ContactoService contactoService;
    private final Path raiz;

    public FotoController(ContactoService contactoService,
            @Value("${app.upload-dir}") String uploadDir) {
        this.contactoService = contactoService;
        this.raiz = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @GetMapping("/contactos/{id}/foto")
    public ResponseEntity<Resource> foto(@PathVariable Long id) throws IOException {
        Persona persona = contactoService.obtener(id);
        Path archivo = raiz.resolve(persona.getFotoPath()).normalize();

        if (!archivo.startsWith(raiz) || !Files.isReadable(archivo)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(new FileSystemResource(archivo));
    }
}
