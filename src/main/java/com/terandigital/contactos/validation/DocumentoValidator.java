package com.terandigital.contactos.validation;

import java.util.Locale;
import java.util.regex.Pattern;

import com.terandigital.contactos.model.TipoDocumento;

public final class DocumentoValidator {

    private static final Pattern DNI = Pattern.compile("\\d{8}");
    private static final Pattern CE = Pattern.compile("[A-Z0-9]{9,12}");
    private static final Pattern PASAPORTE = Pattern.compile("[A-Z0-9]{6,12}");
    private static final Pattern UNICO = Pattern.compile("[A-Z0-9]{4,20}");

    private DocumentoValidator() {
    }

    public static String normalizar(TipoDocumento tipo, String numero) {
        if (numero == null) {
            return null;
        }
        String valor = numero.trim();
        if (tipo == TipoDocumento.DNI) {
            return valor.replaceAll("[\\s.\\-]", "");
        }
        return valor.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    public static boolean esValido(TipoDocumento tipo, String numero) {
        if (tipo == null || numero == null) {
            return false;
        }
        String normalizado = normalizar(tipo, numero);
        return switch (tipo) {
            case DNI -> DNI.matcher(normalizado).matches();
            case CE -> CE.matcher(normalizado).matches();
            case PASAPORTE -> PASAPORTE.matcher(normalizado).matches();
            case DOCUMENTO_UNICO -> UNICO.matcher(normalizado).matches();
        };
    }

    public static String mensaje(TipoDocumento tipo) {
        if (tipo == null) {
            return "Elegí un tipo de documento.";
        }
        return switch (tipo) {
            case DNI -> "El DNI debe tener exactamente 8 dígitos.";
            case CE -> "El CE debe tener entre 9 y 12 caracteres alfanuméricos.";
            case PASAPORTE -> "El pasaporte debe tener entre 6 y 12 caracteres alfanuméricos.";
            case DOCUMENTO_UNICO -> "El documento único debe tener entre 4 y 20 caracteres alfanuméricos.";
        };
    }
}
