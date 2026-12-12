package br.ufg.sate.integrador;

import java.util.Locale;

/** Separa ambientes e distingue eventos de origem de comandos de réplica. */
public record Canais(String prefixo) {

    public Canais {
        if (prefixo == null || !prefixo.matches("[a-zA-Z0-9_-]{1,60}")) {
            throw new IllegalArgumentException("Prefixo Redis inválido.");
        }
    }

    public String eventos(Evento.Origem origem) {
        return canal(origem, "events");
    }

    public String comandos(Evento.Origem destino) {
        return canal(destino, "commands");
    }

    public String erros() {
        return prefixo + ":integration:errors";
    }

    public String confirmacoes() {
        return prefixo + ":integration:ack";
    }

    private String canal(Evento.Origem origem, String sufixo) {
        return prefixo + ":" + origem.name().toLowerCase(Locale.ROOT) + ":" + sufixo;
    }
}
