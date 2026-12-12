package com.terandigital.contactos.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.terandigital.contactos.model.TipoDocumento;

class DocumentoValidatorTest {

    @Test
    void deberiaAceptarDniDeOchoDigitos() {
        assertThat(DocumentoValidator.esValido(TipoDocumento.DNI, "01234567")).isTrue();
        assertThat(DocumentoValidator.esValido(TipoDocumento.DNI, "1234567")).isFalse();
        assertThat(DocumentoValidator.esValido(TipoDocumento.DNI, "1234567A")).isFalse();
    }

    @Test
    void deberiaAceptarCeDeNueveADoceAlfanumerico() {
        assertThat(DocumentoValidator.esValido(TipoDocumento.CE, "001234567")).isTrue();
        assertThat(DocumentoValidator.esValido(TipoDocumento.CE, "001234567A")).isTrue();
        assertThat(DocumentoValidator.esValido(TipoDocumento.CE, "00123456")).isFalse();
    }

    @Test
    void deberiaAceptarPasaporteDeSeisADoce() {
        assertThat(DocumentoValidator.esValido(TipoDocumento.PASAPORTE, "AB1234")).isTrue();
        assertThat(DocumentoValidator.esValido(TipoDocumento.PASAPORTE, "AB123")).isFalse();
    }

    @Test
    void deberiaAceptarDocumentoUnicoDeCuatroAVeinte() {
        assertThat(DocumentoValidator.esValido(TipoDocumento.DOCUMENTO_UNICO, "DU12")).isTrue();
        assertThat(DocumentoValidator.esValido(TipoDocumento.DOCUMENTO_UNICO, "DU1")).isFalse();
    }

    @Test
    void deberiaNormalizarDniYNoDni() {
        assertThat(DocumentoValidator.normalizar(TipoDocumento.DNI, " 12.345.678 ")).isEqualTo("12345678");
        assertThat(DocumentoValidator.normalizar(TipoDocumento.DNI, "12-345-678")).isEqualTo("12345678");
        assertThat(DocumentoValidator.normalizar(TipoDocumento.CE, " ab-123456 ")).isEqualTo("AB123456");
    }
}
