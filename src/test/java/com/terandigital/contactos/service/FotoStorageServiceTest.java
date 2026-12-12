package com.terandigital.contactos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.terandigital.contactos.exception.ReglaNegocioException;

class FotoStorageServiceTest {

    @TempDir
    Path directorio;

    private FotoStorageService service;

    @BeforeEach
    void prepararServicio() {
        service = new FotoStorageService(directorio.toString());
    }

    @Test
    void deberiaGuardarYRecodificarJpeg() throws IOException {
        String nombre = service.guardar(imagen(200, 200, "jpg", "image/jpeg"));

        Path archivo = service.resolver(nombre);
        assertThat(archivo).isNotNull();
        assertThat(Files.exists(archivo)).isTrue();
        assertThat(nombre).endsWith(".jpg");

        BufferedImage leida = ImageIO.read(archivo.toFile());
        assertThat(leida).isNotNull();
        assertThat(leida.getWidth()).isEqualTo(200);
        assertThat(leida.getHeight()).isEqualTo(200);
    }

    @Test
    void deberiaRecodificarPngAJpeg() throws IOException {
        String nombre = service.guardar(imagen(200, 200, "png", "image/png"));

        assertThat(nombre).endsWith(".jpg");
        assertThat(ImageIO.read(service.resolver(nombre).toFile())).isNotNull();
    }

    @Test
    void deberiaRechazarImagenMenorA200() throws IOException {
        assertThatThrownBy(() -> service.guardar(imagen(199, 199, "jpg", "image/jpeg")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("200×200");
    }

    @Test
    void deberiaRechazarContenidoQueNoEsImagen() {
        MockMultipartFile archivo = new MockMultipartFile(
                "foto", "foto.jpg", "image/jpeg", "no soy una imagen".getBytes());

        assertThatThrownBy(() -> service.guardar(archivo))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no es una imagen válida");
    }

    @Test
    void deberiaRechazarArchivoMayorA2MB() {
        byte[] contenido = new byte[2 * 1024 * 1024 + 1];
        MockMultipartFile archivo = new MockMultipartFile(
                "foto", "foto.jpg", "image/jpeg", contenido);

        assertThatThrownBy(() -> service.guardar(archivo))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("2 MB");
    }

    @Test
    void deberiaBloquearPathTraversal() {
        assertThat(service.resolver("../fuera.jpg")).isNull();
        assertThat(service.resolver("..\\fuera.jpg")).isNull();
    }

    private MockMultipartFile imagen(int ancho, int alto, String formato,
            String contentType) throws IOException {
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = imagen.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, ancho, alto);
        } finally {
            graphics.dispose();
        }

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        if (!ImageIO.write(imagen, formato, salida)) {
            throw new IllegalStateException("No se pudo generar la imagen de prueba.");
        }
        return new MockMultipartFile("foto", "foto." + formato, contentType, salida.toByteArray());
    }
}
