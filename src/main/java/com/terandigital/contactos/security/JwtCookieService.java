package com.terandigital.contactos.security;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtCookieService {

    public static final String COOKIE_NAME = "access_token";
    private static final Duration DURACION = Duration.ofDays(7);

    private final boolean secure;

    public JwtCookieService(@Value("${app.cookie-secure}") boolean secure) {
        this.secure = secure;
    }

    public void agregar(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, construir(token, DURACION).toString());
    }

    public void limpiar(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, construir("", Duration.ZERO).toString());
    }

    public String extraer(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private ResponseCookie construir(String valor, Duration duracion) {
        return ResponseCookie.from(COOKIE_NAME, valor)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(duracion)
                .build();
    }
}
