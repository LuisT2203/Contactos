package com.terandigital.contactos.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.terandigital.contactos.model.Usuario;
import com.terandigital.contactos.repository.UsuarioRepository;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtLoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final JwtCookieService cookieService;
    private final UsuarioRepository usuarioRepository;

    public JwtLoginSuccessHandler(JwtService jwtService, JwtCookieService cookieService,
            UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        this.usuarioRepository = usuarioRepository;
        setDefaultTargetUrl("/contactos");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        String token = jwtService.generarToken(usuario.getEmail(), usuario.getTokenVersion());
        cookieService.agregar(response, token);
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
