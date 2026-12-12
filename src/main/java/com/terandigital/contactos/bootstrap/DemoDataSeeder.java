package com.terandigital.contactos.bootstrap;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.terandigital.contactos.model.Cliente;
import com.terandigital.contactos.model.Correo;
import com.terandigital.contactos.model.Persona;
import com.terandigital.contactos.model.Proveedor;
import com.terandigital.contactos.model.Telefono;
import com.terandigital.contactos.model.TipoDocumento;
import com.terandigital.contactos.model.TipoTelefono;
import com.terandigital.contactos.repository.PersonaRepository;

/**
 * Carga seis contactos ficticios si la base está vacía.
 *
 * <p>Las fotos se generan como avatares de iniciales para no meter binarios en
 * el repositorio y para respetar la regla de que cada contacto tiene foto. El
 * seed se apaga con {@code CONTACTOS_SEED_DEMO_DATA=false} y no corre en tests.</p>
 */
@Component
@Profile("!test")
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private static final List<Color> PALETA = List.of(
            new Color(0xB24A2F),
            new Color(0x2F6B4F),
            new Color(0x345E8D),
            new Color(0x795606),
            new Color(0x7A3E5C),
            new Color(0x4F6D7A));

    private final PersonaRepository personaRepository;
    private final String uploadDir;

    public DemoDataSeeder(PersonaRepository personaRepository,
            @Value("${app.upload-dir}") String uploadDir) {
        this.personaRepository = personaRepository;
        this.uploadDir = uploadDir;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (personaRepository.count() > 0) {
            log.info("Seed demo omitido: ya existen contactos en la base.");
            return;
        }

        Path directorio = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(directorio);

        List<Persona> personas = List.of(
                cliente("María Fernanda", "Quispe Rojas", TipoDocumento.DNI, "70000001",
                        "900000001", "maria.quispe@demo.local",
                        "Compra uniformes y útiles escolares; prefiere contacto por correo.",
                        directorio, 0),
                cliente("Carlos Alberto", "Mendoza Vargas", TipoDocumento.DNI, "70000002",
                        "900000002", "carlos.mendoza@demo.local",
                        "Pide reposición de papelería cada inicio de mes.",
                        directorio, 1),
                cliente("Lucía", "Torres Salazar", TipoDocumento.CE, "CE0000003",
                        "900000003", "lucia.torres@demo.local",
                        "Cliente recurrente; prefiere WhatsApp para coordinaciones.",
                        directorio, 2),
                proveedor("Jorge", "Ramírez", TipoDocumento.DNI, "70000004",
                        "900000004", "jorge.ramirez@demo.local",
                        "Distribuidora Andina S.A.C.", "Útiles escolares, papel y cartón.",
                        directorio, 3),
                proveedor("Ana", "Salazar", TipoDocumento.DNI, "70000005",
                        "900000005", "ana.salazar@demo.local",
                        "Tecnología Perú E.I.R.L.", "Equipos de cómputo y accesorios.",
                        directorio, 4),
                proveedor("Luis", "Paredes", TipoDocumento.CE, "CE0000006",
                        "900000006", "luis.paredes@demo.local",
                        "Importaciones Lima S.A.C.", "Mobiliario y archivadores.",
                        directorio, 5));

        personaRepository.saveAll(personas);
        log.info("Seed demo: {} contactos ficticios creados. Fotos en {}.",
                personas.size(), directorio);
    }

    private Cliente cliente(String nombres, String apellidos, TipoDocumento tipoDocumento,
            String numeroDocumento, String telefono, String correo, String preferencias,
            Path directorio, int indice) throws IOException {
        Cliente cliente = new Cliente(nombres, apellidos, tipoDocumento, numeroDocumento,
                crearAvatar(nombres, apellidos, directorio, indice), preferencias);
        cliente.agregarTelefono(new Telefono(telefono, TipoTelefono.CELULAR));
        cliente.agregarCorreo(new Correo(correo));
        return cliente;
    }

    private Proveedor proveedor(String nombres, String apellidos, TipoDocumento tipoDocumento,
            String numeroDocumento, String telefono, String correo, String empresa,
            String productosServicios, Path directorio, int indice) throws IOException {
        Proveedor proveedor = new Proveedor(nombres, apellidos, tipoDocumento, numeroDocumento,
                crearAvatar(nombres, apellidos, directorio, indice), empresa, productosServicios);
        proveedor.agregarTelefono(new Telefono(telefono, TipoTelefono.CELULAR));
        if (indice == 3) {
            proveedor.agregarTelefono(new Telefono("014000004", TipoTelefono.FIJO));
        }
        proveedor.agregarCorreo(new Correo(correo));
        return proveedor;
    }

    private String crearAvatar(String nombres, String apellidos, Path directorio, int indice)
            throws IOException {
        String iniciales = (nombres.substring(0, 1) + apellidos.substring(0, 1))
                .toUpperCase(Locale.ROOT);

        BufferedImage imagen = new BufferedImage(400, 400, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(PALETA.get(indice % PALETA.size()));
            g.fillRect(0, 0, 400, 400);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 150));
            FontMetrics fm = g.getFontMetrics();
            int x = (400 - fm.stringWidth(iniciales)) / 2;
            int y = (400 - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(iniciales, x, y);
        } finally {
            g.dispose();
        }

        String nombreArchivo = "seed-" + UUID.randomUUID() + ".jpg";
        ImageIO.write(imagen, "jpg", directorio.resolve(nombreArchivo).toFile());
        return nombreArchivo;
    }
}
