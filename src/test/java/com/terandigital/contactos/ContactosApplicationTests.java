package com.terandigital.contactos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.terandigital.contactos.model.Cliente;
import com.terandigital.contactos.model.TipoDocumento;
import com.terandigital.contactos.model.Usuario;
import com.terandigital.contactos.repository.PersonaRepository;
import com.terandigital.contactos.repository.UsuarioRepository;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContactosApplicationTests {

    private static final Pattern CSRF_INPUT =
            Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PersonaRepository personaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void prepararDatos() {
        personaRepository.deleteAll();
        if (!usuarioRepository.existsByEmailIgnoreCase("admin@demo.local")) {
            usuarioRepository.save(new Usuario("Administrador", "admin@demo.local",
                    passwordEncoder.encode("Admin123!")));
        }
    }

    @Test
    void deberiaRedirigirAlLoginSinSesion() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void deberiaMostrarLogin() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Entrá a tu agenda")));
    }

    @Test
    void deberiaIniciarSesionYAccederAlHome() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        assertThat(sesion).isNotNull();

        mockMvc.perform(get("/").cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contactos")));
    }

    @Test
    void deberiaMostrarListaDeContactos() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        assertThat(sesion).isNotNull();

        mockMvc.perform(get("/contactos").cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contactos")))
                .andExpect(content().string(containsString("Todavía no hay contactos")));
    }

    @Test
    void deberiaRechazarTokenViejoTrasCerrarTodasLasSesiones() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesionVieja = login.getResponse().getCookie("access_token");
        assertThat(sesionVieja).isNotNull();

        MvcResult home = mockMvc.perform(get("/").cookie(sesionVieja))
                .andExpect(status().isOk())
                .andReturn();
        Cookie csrf = home.getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrf).isNotNull();

        Matcher matcher = CSRF_INPUT.matcher(home.getResponse().getContentAsString());
        assertThat(matcher.find()).isTrue();
        String csrfToken = matcher.group(1);

        mockMvc.perform(post("/sesiones/cerrar-todas")
                        .cookie(sesionVieja, csrf)
                        .param("_csrf", csrfToken))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?sesionesCerradas"));

        mockMvc.perform(get("/").cookie(sesionVieja))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        MvcResult nuevoLogin = iniciarSesion();
        Cookie sesionNueva = nuevoLogin.getResponse().getCookie("access_token");
        assertThat(sesionNueva).isNotNull();
        mockMvc.perform(get("/").cookie(sesionNueva))
                .andExpect(status().isOk());
    }

    @Test
    void deberiaMantenerElTokenCsrfEntreRequests() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        assertThat(sesion).isNotNull();

        MvcResult primero = mockMvc.perform(get("/contactos").cookie(sesion))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrf = primero.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();

        MvcResult segundo = mockMvc.perform(get("/contactos").cookie(sesion, xsrf))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrfNuevo = segundo.getResponse().getCookie("XSRF-TOKEN");
        if (xsrfNuevo != null) {
            assertThat(xsrfNuevo.getValue()).isEqualTo(xsrf.getValue());
        }
    }

    @Test
    void deberiaRechazarDocumentoDuplicadoDesdeFormulario() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        CsrfForm csrf = csrfDeFormulario(sesion);
        MockMultipartFile foto = fotoValida();

        mockMvc.perform(alta(sesion, csrf, foto,
                        new DatosContacto("DNI", "70000801", "70000801@demo.local", "900000801")))
                .andExpect(status().is3xxRedirection());
        assertThat(personaRepository.count()).isEqualTo(1);

        mockMvc.perform(alta(sesion, csrf, foto,
                        new DatosContacto("DNI", "70000801", "70000802@demo.local", "900000802")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Ya existe un contacto con ese documento")));
        assertThat(personaRepository.count()).isEqualTo(1);
    }

    @Test
    void deberiaPermitirMismoNumeroEnTiposDistintos() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        CsrfForm csrf = csrfDeFormulario(sesion);
        MockMultipartFile foto = fotoValida();

        mockMvc.perform(alta(sesion, csrf, foto,
                        new DatosContacto("DNI", "12345678", "mismo.dni@demo.local", "900000811")))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(alta(sesion, csrf, foto,
                        new DatosContacto("PASAPORTE", "12345678",
                                "mismo.pasaporte@demo.local", "900000812")))
                .andExpect(status().is3xxRedirection());

        assertThat(personaRepository.count()).isEqualTo(2);
    }

    @Test
    void deberiaRechazarTelefonoInvalidoDesdeFormulario() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        CsrfForm csrf = csrfDeFormulario(sesion);

        mockMvc.perform(alta(sesion, csrf, fotoValida(),
                        new DatosContacto("DNI", "70000803", "telefono.invalido@demo.local", "123")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "El teléfono no tiene un formato válido de Perú")));

        assertThat(personaRepository.count()).isZero();
    }

    @Test
    void deberiaRechazarContactoSinMedioDeContactoDesdeFormulario() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        CsrfForm csrf = csrfDeFormulario(sesion);

        mockMvc.perform(alta(sesion, csrf, fotoValida(),
                        new DatosContacto("DNI", "70000804", null, null)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Agregá al menos un teléfono o un correo.")));

        assertThat(personaRepository.count()).isZero();
    }

    @Test
    void deberiaRechazarCorreoDuplicadoDesdeFormulario() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        CsrfForm csrf = csrfDeFormulario(sesion);
        MockMultipartFile foto = fotoValida();

        mockMvc.perform(alta(sesion, csrf, foto,
                        new DatosContacto("DNI", "70000805", "duplicado@demo.local", "900000805")))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(alta(sesion, csrf, foto,
                        new DatosContacto("DNI", "70000806", "duplicado@demo.local", "900000806")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Ese correo ya está asignado a otro contacto.")));

        assertThat(personaRepository.count()).isEqualTo(1);
    }

    @Test
    void deberiaRechazarPostSinCsrf() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");

        mockMvc.perform(post("/contactos/1/archivar").cookie(sesion))
                .andExpect(status().isForbidden());
    }

    @Test
    void deberiaEnviarCabecerasDeSeguridad() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Robots-Tag", "noindex, nofollow"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy",
                        "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy",
                        "camera=(), microphone=(), geolocation=()"))
                .andExpect(header().string("Content-Security-Policy",
                        containsString("default-src 'self'")))
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(content().string(containsString(
                        "name=\"robots\" content=\"noindex, nofollow\"")));
    }

    @Test
    void deberiaCrearCookieDeSesionSegura() throws Exception {
        MvcResult login = iniciarSesion();
        String cookies = String.join("\n", login.getResponse().getHeaders("Set-Cookie"));

        assertThat(cookies)
                .contains("access_token=")
                .contains("HttpOnly")
                .contains("SameSite=Lax")
                .contains("Path=/");
    }

    @Test
    void deberiaMostrarError404SinDetalles() throws Exception {
        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");

        mockMvc.perform(get("/contactos/999999").cookie(sesion))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/error")
                        .accept(MediaType.TEXT_HTML)
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
                        .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/contactos/999999")
                        .cookie(sesion))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("No encontramos esa página")))
                .andExpect(content().string(not(containsString("ResponseStatusException"))))
                .andExpect(content().string(not(containsString("Whitelabel"))));
    }

    @Test
    void deberiaArchivarYRestaurarContacto() throws Exception {
        Cliente cliente = personaRepository.saveAndFlush(new Cliente(
                "Contacto", "Archivable", TipoDocumento.DNI, "70000123", "test.jpg", null));

        MvcResult login = iniciarSesion();
        Cookie sesion = login.getResponse().getCookie("access_token");
        assertThat(sesion).isNotNull();

        mockMvc.perform(get("/contactos").cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contacto Archivable")));

        MvcResult detalle = mockMvc.perform(get("/contactos/" + cliente.getId()).cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Archivar")))
                .andReturn();
        CsrfForm csrfArchivar = csrfDe(detalle);

        mockMvc.perform(post("/contactos/" + cliente.getId() + "/archivar")
                        .cookie(sesion, csrfArchivar.cookie())
                        .param("_csrf", csrfArchivar.token()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/contactos"));

        assertThat(personaRepository.findById(cliente.getId()).orElseThrow().isArchivado()).isTrue();
        assertThat(personaRepository.existsByTipoDocumentoAndNumeroDocumento(
                TipoDocumento.DNI, "70000123")).isTrue();

        mockMvc.perform(get("/contactos").cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Contacto Archivable"))));

        mockMvc.perform(get("/contactos?archivados=true").cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contacto Archivable")));

        mockMvc.perform(get("/contactos/" + cliente.getId() + "/editar").cookie(sesion))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/contactos/" + cliente.getId()));

        MvcResult detalleArchivado = mockMvc.perform(
                        get("/contactos/" + cliente.getId()).cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Restaurar")))
                .andReturn();
        CsrfForm csrfRestaurar = csrfDe(detalleArchivado);

        mockMvc.perform(post("/contactos/" + cliente.getId() + "/restaurar")
                        .cookie(sesion, csrfRestaurar.cookie())
                        .param("_csrf", csrfRestaurar.token()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/contactos/" + cliente.getId()));

        assertThat(personaRepository.findById(cliente.getId()).orElseThrow().isArchivado()).isFalse();

        mockMvc.perform(get("/contactos/" + cliente.getId() + "/editar").cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Archivable")));
    }

    private MockMultipartHttpServletRequestBuilder alta(Cookie sesion, CsrfForm csrf,
            MockMultipartFile foto, DatosContacto datos) {
        MockMultipartHttpServletRequestBuilder request = multipart("/contactos");
        request.file(foto);
        request.cookie(sesion, csrf.cookie());
        request.param("_csrf", csrf.token());
        request.param("tipoContacto", "CLIENTE");
        request.param("tipoDocumento", datos.tipoDocumento());
        request.param("nombres", "Prueba");
        request.param("apellidos", "Integracion");
        request.param("numeroDocumento", datos.numeroDocumento());

        if (datos.telefono() != null) {
            request.param("telefonos[0].tipo", "CELULAR");
            request.param("telefonos[0].numero", datos.telefono());
        }
        if (datos.correo() != null) {
            request.param("correos[0].direccion", datos.correo());
        }
        return request;
    }

    private MockMultipartFile fotoValida() throws IOException {
        BufferedImage imagen = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = imagen.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, imagen.getWidth(), imagen.getHeight());
        } finally {
            graphics.dispose();
        }

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        if (!ImageIO.write(imagen, "jpg", salida)) {
            throw new IllegalStateException("No se pudo generar la foto de prueba.");
        }
        return new MockMultipartFile("foto", "foto.jpg", "image/jpeg", salida.toByteArray());
    }

    private CsrfForm csrfDeFormulario(Cookie sesion) throws Exception {
        MvcResult formulario = mockMvc.perform(get("/contactos/nuevo").cookie(sesion))
                .andExpect(status().isOk())
                .andReturn();
        return csrfDe(formulario);
    }

    private CsrfForm csrfDe(MvcResult result) throws Exception {
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        Matcher matcher = CSRF_INPUT.matcher(result.getResponse().getContentAsString());
        assertThat(matcher.find()).isTrue();
        return new CsrfForm(cookie, matcher.group(1));
    }

    private record CsrfForm(Cookie cookie, String token) {
    }

    private record DatosContacto(String tipoDocumento, String numeroDocumento,
            String correo, String telefono) {
    }

    private MvcResult iniciarSesion() throws Exception {
        MvcResult paginaLogin = mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andReturn();

        Cookie csrf = paginaLogin.getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrf).isNotNull();

        Matcher matcher = CSRF_INPUT.matcher(paginaLogin.getResponse().getContentAsString());
        assertThat(matcher.find()).isTrue();
        String csrfToken = matcher.group(1);

        return mockMvc.perform(post("/login")
                        .cookie(csrf)
                        .param("_csrf", csrfToken)
                        .param("username", "admin@demo.local")
                        .param("password", "Admin123!"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
    }
}
