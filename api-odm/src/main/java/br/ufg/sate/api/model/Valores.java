package br.ufg.sate.api.model;

import br.ufg.sate.api.exception.DadosInvalidos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.regex.Pattern;

/** Normalização compartilhada pelos documentos e pelas consultas. */
public final class Valores {

    private static final Pattern CPF = Pattern.compile("[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}");
    private static final Pattern UUID_CANONICO = Pattern.compile("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    private Valores() {}

    public static String uuid(String valor) {
        if (valor == null || !UUID_CANONICO.matcher(valor).matches()) {
            throw new DadosInvalidos("Informe um UUID no formato canônico.");
        }
        return UUID.fromString(valor).toString();
    }

    public static String cpf(String valor) {
        String cpf = texto(valor);
        if (!CPF.matcher(cpf).matches()) {
            throw new DadosInvalidos("O CPF deve conter 11 dígitos, com ou sem máscara.");
        }
        return cpf.replace(".", "").replace("-", "");
    }

    public static String texto(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new DadosInvalidos("Informe os campos de texto obrigatórios.");
        }
        return valor.strip();
    }

    public static BigDecimal dinheiro(BigDecimal valor) {
        if (valor == null || valor.signum() < 0) {
            throw new DadosInvalidos("Informe um valor monetário não negativo.");
        }
        try {
            valor.movePointRight(2).longValueExact();
            return valor.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new DadosInvalidos("Valor fora da precisão ou do intervalo de centavos.", ex);
        }
    }

    static Instant instante(Instant valor) {
        if (valor == null) {
            throw new DadosInvalidos("Informe a data obrigatória.");
        }
        return valor.truncatedTo(ChronoUnit.MILLIS);
    }
}
