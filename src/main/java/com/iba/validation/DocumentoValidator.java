package com.iba.validation;

/** Regras de documentos: CPF para brasileiros; passaporte ou RNE para estrangeiros. */
public final class DocumentoValidator {

    public static final String BRASILEIRO = "BRASILEIRO";
    public static final String ESTRANGEIRO = "ESTRANGEIRO";

    public record Documentos(String nacionalidade, String cpf, String passaporte, String rne) {}

    private DocumentoValidator() {}

    public static Documentos validar(String nacionalidade, String cpf, String passaporte, String rne) {
        String nac = vazio(nacionalidade) ? BRASILEIRO : nacionalidade.trim().toUpperCase();
        if (!nac.equals(BRASILEIRO) && !nac.equals(ESTRANGEIRO)) {
            throw new IllegalArgumentException("Nacionalidade inválida");
        }

        String cpfLimpo = limpar(cpf);
        if (cpfLimpo != null && !cpfValido(cpfLimpo)) {
            throw new IllegalArgumentException("CPF inválido");
        }

        if (nac.equals(BRASILEIRO)) {
            if (cpfLimpo == null) {
                throw new IllegalArgumentException("CPF é obrigatório para brasileiros");
            }
            return new Documentos(nac, cpfLimpo, null, null);
        }

        String passaporteLimpo = documentoEstrangeiro(passaporte, "Passaporte");
        String rneLimpo = documentoEstrangeiro(rne, "RNE");
        if (passaporteLimpo == null && rneLimpo == null) {
            throw new IllegalArgumentException("Estrangeiros devem informar o passaporte ou o RNE");
        }
        return new Documentos(nac, cpfLimpo, passaporteLimpo, rneLimpo);
    }

    /** Confere os dois dígitos verificadores (módulo 11). Aceita com ou sem máscara. */
    public static boolean cpfValido(String cpf) {
        if (cpf == null) return false;
        String n = cpf.replaceAll("[.\\-\\s]", "");
        // 11 dígitos, rejeitando sequências repetidas (ex.: 111.111.111-11)
        if (!n.matches("[0-9]{11}") || n.matches("(.)\\1{10}")) return false;
        return digito(n, 9) == n.charAt(9) - '0' && digito(n, 10) == n.charAt(10) - '0';
    }

    private static int digito(String n, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (n.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static String documentoEstrangeiro(String valor, String nome) {
        String limpo = limpar(valor);
        if (limpo == null) return null;
        limpo = limpo.toUpperCase();
        if (!limpo.matches("[A-Z0-9]{5,20}")) {
            throw new IllegalArgumentException(nome + " inválido");
        }
        return limpo;
    }

    /** Remove máscara; texto vazio vira null (evita duplicidade de "" na coluna única). */
    private static String limpar(String valor) {
        if (vazio(valor)) return null;
        String limpo = valor.replaceAll("[.\\-/\\s]", "");
        return limpo.isEmpty() ? null : limpo;
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
