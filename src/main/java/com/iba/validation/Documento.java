package com.iba.validation;

import java.util.Locale;
import java.util.Set;

/** O tipo determina a nacionalidade cadastral. CPF é armazenado sem máscara. */
public record Documento(String tipo, String numero) {
    private static final Set<String> ESTRANGEIROS = Set.of("PASSAPORTE", "RNE");

    public static Documento validar(String nacionalidade, String tipo, String cpf, String numero) {
        // Compatibilidade com clientes que só enviavam o campo cpf.
        if (nacionalidade == null && tipo == null && vazio(numero)) nacionalidade = "BRASILEIRA";
        if ("BRASILEIRA".equals(nacionalidade)) {
            if ((tipo != null && !"CPF".equals(tipo)) || !vazio(numero)) {
                throw new IllegalArgumentException("Para brasileiros, informe somente o CPF.");
            }
            if (vazio(cpf)) throw new IllegalArgumentException("CPF obrigatório para brasileiros.");
            String valor = cpf.strip();
            if (!valor.matches("[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}")) {
                throw new IllegalArgumentException("Informe o CPF com 11 dígitos.");
            }
            valor = valor.replace(".", "").replace("-", "");
            if (valor.chars().distinct().count() == 1 || !confere(valor, 9) || !confere(valor, 10)) {
                throw new IllegalArgumentException("CPF inválido. Confira os dígitos.");
            }
            return new Documento("CPF", valor);
        }
        if (!"ESTRANGEIRA".equals(nacionalidade)) {
            throw new IllegalArgumentException("Informe a nacionalidade.");
        }
        if (!vazio(cpf) || tipo == null || !ESTRANGEIROS.contains(tipo) || vazio(numero)) {
            throw new IllegalArgumentException("Informe passaporte ou RNE para estrangeiros.");
        }
        String valor = numero.strip();
        if (valor.length() > 40 || !valor.matches("[A-Za-z0-9]+(?:[ .-][A-Za-z0-9]+)*")) {
            throw new IllegalArgumentException("Confira o formato do passaporte ou RNE.");
        }
        valor = valor.replaceAll("[ .-]", "").toUpperCase(Locale.ROOT);
        if (valor.length() < 3 || valor.length() > 30) {
            throw new IllegalArgumentException("Use de 3 a 30 letras ou dígitos no documento estrangeiro.");
        }
        return new Documento(tipo, valor);
    }

    @Override
    public String toString() { return "Documento[" + tipo + "]"; }

    public String cpf() { return "CPF".equals(tipo) ? numero : null; }
    public String estrangeiro() { return "CPF".equals(tipo) ? null : numero; }

    public static String mascara(String tipo, String cpf, String estrangeiro) {
        String valor = "CPF".equals(tipo) ? cpf : estrangeiro;
        if (vazio(valor)) return "Pendente";
        String limpo = valor.replaceAll("[^A-Za-z0-9]", "");
        return tipo + " •••" + (limpo.length() > 4 ? limpo.substring(limpo.length() - 2) : "");
    }

    private static boolean vazio(String s) { return s == null || s.isBlank(); }

    private static boolean confere(String cpf, int posicao) {
        int soma = 0;
        for (int i = 0; i < posicao; i++) {
            soma += (cpf.charAt(i) - '0') * (posicao + 1 - i);
        }
        int resto = soma % 11;
        return (resto < 2 ? 0 : 11 - resto) == cpf.charAt(posicao) - '0';
    }
}
