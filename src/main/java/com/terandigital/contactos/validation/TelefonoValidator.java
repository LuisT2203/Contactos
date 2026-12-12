package com.terandigital.contactos.validation;

import java.util.regex.Pattern;

import com.terandigital.contactos.model.TipoTelefono;

public final class TelefonoValidator {

    private static final Pattern CELULAR = Pattern.compile("9\\d{8}");
    private static final Pattern FIJO = Pattern.compile(
            "0(1[2-8]\\d{6}|(4[1-4]|5[1-46]|6[1-7]|7[2-46]|8[2-4])[2-8]\\d{5})");

    private TelefonoValidator() {
    }

    public static String normalizar(String numero) {
        if (numero == null) {
            return null;
        }
        String limpio = numero.trim().replaceAll("[\\s\\-().]", "");

        if (limpio.startsWith("+51")) {
            limpio = limpio.substring(3);
        } else if (limpio.startsWith("0051")) {
            limpio = limpio.substring(4);
        }

        if (limpio.matches("\\d{7}")) {
            return "01" + limpio;
        }
        if (limpio.matches("[14-8]\\d{7}")) {
            return "0" + limpio;
        }
        return limpio;
    }

    public static boolean esValido(TipoTelefono tipo, String numero) {
        if (tipo == null || numero == null || numero.isBlank()) {
            return false;
        }
        String normalizado = normalizar(numero);
        return switch (tipo) {
            case CELULAR -> CELULAR.matcher(normalizado).matches();
            case FIJO -> FIJO.matcher(normalizado).matches();
        };
    }

    public static boolean esNumeroValido(String numero) {
        if (numero == null || numero.isBlank()) {
            return false;
        }
        String normalizado = normalizar(numero);
        return CELULAR.matcher(normalizado).matches() || FIJO.matcher(normalizado).matches();
    }

    public static String mensaje(TipoTelefono tipo) {
        if (tipo == TipoTelefono.CELULAR) {
            return "El celular debe tener 9 dígitos y empezar con 9.";
        }
        return "El fijo debe tener código de área y un número válido de Perú.";
    }
}
