package com.terandigital.contactos.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;

@Service
public class JwtService {

    private static final Duration VALIDEZ = Duration.ofDays(7);
    private static final Duration VENTANA_RENOVACION = Duration.ofDays(3);

    @Value("${app.jwt.secret}")
    private String secretoBase64;

    private SecretKey clave;

    @PostConstruct
    void inicializar() {
        if (secretoBase64 == null || secretoBase64.isBlank()) {
            throw new IllegalStateException(
                    "Falta CONTACTOS_JWT_SECRET. Generá una clave base64 de al menos 32 bytes.");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(secretoBase64.trim());
            if (bytes.length < 32) {
                throw new IllegalStateException(
                        "CONTACTOS_JWT_SECRET debe tener al menos 32 bytes en base64.");
            }
            clave = Keys.hmacShaKeyFor(bytes);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "CONTACTOS_JWT_SECRET no es base64 válido.", e);
        }
    }

    public String generarToken(String email, int version) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("ver", version)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(VALIDEZ)))
                .signWith(clave)
                .compact();
    }

    public String extraerEmail(String token) {
        return parsear(token).getSubject();
    }

    public boolean esValido(String token, UserDetails userDetails, int version) {
        try {
            Claims claims = parsear(token);
            Integer versionToken = claims.get("ver", Integer.class);
            return claims.getSubject().equalsIgnoreCase(userDetails.getUsername())
                    && versionToken != null
                    && versionToken == version
                    && claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    public boolean convieneRenovar(String token) {
        try {
            Date expiracion = parsear(token).getExpiration();
            return expiracion.toInstant().isBefore(Instant.now().plus(VENTANA_RENOVACION));
        } catch (Exception e) {
            return false;
        }
    }

    private Claims parsear(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
