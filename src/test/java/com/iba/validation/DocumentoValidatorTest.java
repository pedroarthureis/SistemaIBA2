package com.iba.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DocumentoValidatorTest {

    @Test
    void confereDigitosDoCpf() {
        assertTrue(DocumentoValidator.cpfValido("529.982.247-25"));
        assertTrue(DocumentoValidator.cpfValido("52998224725"));
        assertFalse(DocumentoValidator.cpfValido("52998224724"));
        assertFalse(DocumentoValidator.cpfValido("11111111111"));
        assertFalse(DocumentoValidator.cpfValido("123"));
        assertFalse(DocumentoValidator.cpfValido(null));
    }

    @Test
    void brasileiroPrecisaDeCpf() {
        assertThrows(IllegalArgumentException.class,
                () -> DocumentoValidator.validar("BRASILEIRO", "", null, null));
        assertThrows(IllegalArgumentException.class,
                () -> DocumentoValidator.validar(null, null, "AB123456", null));
    }

    @Test
    void estrangeiroPrecisaDePassaporteOuRne() {
        assertThrows(IllegalArgumentException.class,
                () -> DocumentoValidator.validar("ESTRANGEIRO", null, " ", ""));
        var doc = DocumentoValidator.validar("ESTRANGEIRO", "", "ab123456", "");
        assertEquals("AB123456", doc.passaporte());
        assertNull(doc.cpf());
        assertNull(doc.rne());
        assertEquals("V1234567", DocumentoValidator.validar("ESTRANGEIRO", null, null, "V123456-7").rne());
    }
}
