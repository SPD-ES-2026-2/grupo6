package br.ufg.sate.desktop.util;

import br.ufg.sate.desktop.model.StatusOrdemServico;
import br.ufg.sate.desktop.persistence.converter.CentavosPersister;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

/** Formatos exibidos pela interface em português brasileiro. */
public final class Formatos {
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", BRASIL);
    private static final Pattern MOEDA = Pattern.compile("(?:[0-9]+|[0-9]{1,3}(?:\\.[0-9]{3})+)(?:,[0-9]{1,2})?");

    private Formatos() { }

    public static String moeda(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(BRASIL).format(valor).replace('\u00a0', ' ').replace('\u202f', ' ');
    }

    public static BigDecimal lerMoeda(String texto) {
        String valor = texto == null ? "" : texto.replace('\u00a0', ' ').replace('\u202f', ' ').strip();
        if (valor.startsWith("R$")) {
            valor = valor.substring(2).strip();
        }
        if (!MOEDA.matcher(valor).matches()) {
            throw new IllegalArgumentException("Informe um valor não negativo, como 100,00, com até duas casas decimais.");
        }
        return CentavosPersister.normalizar(new BigDecimal(valor.replace(".", "").replace(',', '.')));
    }

    public static String entradaMoeda(BigDecimal valor) {
        return valor.toPlainString().replace('.', ',');
    }

    public static String data(Instant valor) {
        return data(valor, ZoneId.systemDefault());
    }

    public static String data(Instant valor, ZoneId zona) {
        return valor == null ? "—" : DATA.withZone(zona).format(valor);
    }

    public static String estado(StatusOrdemServico estado) {
        return switch (estado) {
            case ABERTA -> "Aberta";
            case EM_DIAGNOSTICO -> "Em diagnóstico";
            case AGUARDANDO_APROVACAO -> "Aguardando aprovação";
            case EM_MANUTENCAO -> "Em manutenção";
            case CONCLUIDA -> "Concluída";
            case ENTREGUE -> "Entregue";
            case CANCELADA -> "Cancelada";
        };
    }
}
