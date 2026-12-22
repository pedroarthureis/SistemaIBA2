package com.iba.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class DocumentoTest {
    @ParameterizedTest
    @ValueSource(strings = {"529.982.247-25", "52998224725", " 52998224725 "})
    void normalizaCpf(String valor) {
        Documento doc = Documento.validar("BRASILEIRA", "CPF", valor, null);
        assertEquals("52998224725", doc.cpf());
        assertNull(doc.estrangeiro());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "00000000000", "11111111111", "99999999999", "52998224735",
            "52998224724", "5299822472", "529982247250", "x52998224725", "529.982247-25"})
    void brasileiroExigeCpfComDoisDigitosValidos(String valor) {
        assertThrows(IllegalArgumentException.class, () -> Documento.validar("BRASILEIRA", "CPF", valor, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PASSAPORTE", "RNE"})
    void normalizaDocumentoEstrangeiroSemCpf(String tipo) {
        Documento doc = Documento.validar("ESTRANGEIRA", tipo, null, " ab-12.3 45 ");
        assertNull(doc.cpf());
        assertEquals("AB12345", doc.estrangeiro());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a", "----", "<abc>", "A123456789012345678901234567890"})
    void estrangeiroExigeNumero(String numero) {
        assertThrows(IllegalArgumentException.class, () -> Documento.validar("ESTRANGEIRA", "RNE", null, numero));
    }

    @Test
    void impedeCombinarTiposOuInformarNacionalidadeDesconhecida() {
        assertThrows(IllegalArgumentException.class, () -> Documento.validar("OUTRA", "CPF", "52998224725", null));
        assertThrows(IllegalArgumentException.class, () -> Documento.validar("ESTRANGEIRA", "RG", null, "A123"));
        assertThrows(IllegalArgumentException.class, () -> Documento.validar("ESTRANGEIRA", null, null, "A123"));
        assertThrows(IllegalArgumentException.class, () -> Documento.validar("ESTRANGEIRA", "RNE", "52998224725", "A123"));
        assertThrows(IllegalArgumentException.class, () -> Documento.validar("BRASILEIRA", "CPF", "52998224725", "A123"));
    }
}
