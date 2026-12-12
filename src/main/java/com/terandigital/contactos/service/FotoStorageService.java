package com.terandigital.contactos.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.terandigital.contactos.exception.ReglaNegocioException;

@Service
public class FotoStorageService {

    private static final Logger log = LoggerFactory.getLogger(FotoStorageService.class);
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final int MIN_LADO = 200;
    private static final int MAX_LADO = 4000;

    private final Path raiz;

    public FotoStorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.raiz = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException("La foto es obligatoria.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new ReglaNegocioException("La foto no puede superar 2 MB.");
        }

        String contentType = archivo.getContentType();
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType)) {
            throw new ReglaNegocioException("La foto debe ser JPG o PNG.");
        }

        BufferedImage original;
        try (InputStream entrada = archivo.getInputStream()) {
            original = ImageIO.read(entrada);
        } catch (IOException e) {
            throw new ReglaNegocioException("No pudimos leer la foto.");
        }
        if (original == null) {
            throw new ReglaNegocioException("La foto no es una imagen válida.");
        }
        if (original.getWidth() < MIN_LADO || original.getHeight() < MIN_LADO
                || original.getWidth() > MAX_LADO || original.getHeight() > MAX_LADO) {
            throw new ReglaNegocioException("La foto debe medir entre 200×200 y 4000×4000.");
        }

        String nombre = UUID.randomUUID() + ".jpg";
        try {
            Files.createDirectories(raiz);
            BufferedImage salida = new BufferedImage(
                    original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = salida.createGraphics();
            try {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, salida.getWidth(), salida.getHeight());
                g.drawImage(original, 0, 0, null);
            } finally {
                g.dispose();
            }
            if (!ImageIO.write(salida, "jpg", raiz.resolve(nombre).toFile())) {
                throw new ReglaNegocioException("No pudimos guardar la foto.");
            }
        } catch (IOException e) {
            throw new ReglaNegocioException("No pudimos guardar la foto.");
        }
        return nombre;
    }

    public Path resolver(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        Path archivo = raiz.resolve(nombre).normalize();
        return archivo.startsWith(raiz) ? archivo : null;
    }

    public void eliminar(String nombre) {
        Path archivo = resolver(nombre);
        if (archivo == null) {
            return;
        }
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            log.warn("No se pudo eliminar la foto {}", nombre, e);
        }
    }
}
