package com.terandigital.contactos.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.terandigital.contactos.model.TipoTelefono;

class TelefonoValidatorTest {

    @Test
    void deberiaAceptarCelularValidoYNormalizarPrefijo() {
        assertThat(TelefonoValidator.esValido(TipoTelefono.CELULAR, "987654321")).isTrue();
        assertThat(TelefonoValidator.esValido(TipoTelefono.CELULAR, "+51 987 654 321")).isTrue();
        assertThat(TelefonoValidator.normalizar("+51 987 654 321")).isEqualTo("987654321");
    }

    @Test
    void deberiaRechazarCelularInvalido() {
        assertThat(TelefonoValidator.esValido(TipoTelefono.CELULAR, "98765432")).isFalse();
        assertThat(TelefonoValidator.esValido(TipoTelefono.CELULAR, "887654321")).isFalse();
    }

    @Test
    void deberiaAceptarFijoDeLimaDeSieteDigitos() {
        assertThat(TelefonoValidator.esValido(TipoTelefono.FIJO, "4567890")).isTrue();
        assertThat(TelefonoValidator.normalizar("4567890")).isEqualTo("014567890");
    }

    @Test
    void deberiaAceptarFijoDeProvinciaConArea() {
        assertThat(TelefonoValidator.esValido(TipoTelefono.FIJO, "054234567")).isTrue();
    }

    @Test
    void deberiaRechazarFijoSinArea() {
        assertThat(TelefonoValidator.esValido(TipoTelefono.FIJO, "234567")).isFalse();
    }

    @Test
    void deberiaRechazarFijoConAbonadoInvalido() {
        assertThat(TelefonoValidator.esValido(TipoTelefono.FIJO, "054123456")).isFalse();
        assertThat(TelefonoValidator.esValido(TipoTelefono.FIJO, "011234567")).isFalse();
    }

    @Test
    void deberiaNormalizarParentesisYGuiones() {
        assertThat(TelefonoValidator.normalizar("(01) 456-7890")).isEqualTo("014567890");
    }
}
