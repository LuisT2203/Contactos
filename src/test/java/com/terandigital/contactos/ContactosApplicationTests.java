package com.terandigital.contactos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.terandigital.contactos.model.Usuario;
import com.terandigital.contactos.repository.UsuarioRepository;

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
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void prepararUsuarioDemo() {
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
