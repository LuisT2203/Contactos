package com.terandigital.contactos.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;

import com.terandigital.contactos.model.Usuario;
import com.terandigital.contactos.repository.UsuarioRepository;
import com.terandigital.contactos.security.JwtCookieService;

import jakarta.servlet.http.HttpServletResponse;

@Controller
public class SesionController {

    private final UsuarioRepository usuarioRepository;
    private final JwtCookieService jwtCookieService;

    public SesionController(UsuarioRepository usuarioRepository, JwtCookieService jwtCookieService) {
        this.usuarioRepository = usuarioRepository;
        this.jwtCookieService = jwtCookieService;
    }

    @PostMapping("/sesiones/cerrar-todas")
    @Transactional
    public String cerrarTodas(Authentication authentication, HttpServletResponse response) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        usuario.incrementarTokenVersion();
        usuarioRepository.save(usuario);
        jwtCookieService.limpiar(response);
        return "redirect:/login?sesionesCerradas";
    }
}
