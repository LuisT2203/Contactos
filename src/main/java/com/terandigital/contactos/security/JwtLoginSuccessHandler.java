package com.terandigital.contactos.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtLoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final JwtCookieService cookieService;

    public JwtLoginSuccessHandler(JwtService jwtService, JwtCookieService cookieService) {
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        setDefaultTargetUrl("/");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        String token = jwtService.generarToken(authentication.getName());
        cookieService.agregar(response, token);
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
