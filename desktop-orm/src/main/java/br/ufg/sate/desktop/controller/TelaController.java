package br.ufg.sate.desktop.controller;

import br.ufg.sate.desktop.app.Navegacao;
import br.ufg.sate.desktop.app.ServicosDesktop;
import br.ufg.sate.desktop.util.Mensagens;

/** Contexto compartilhado das telas, com tratamento uniforme de eventos. */
abstract class TelaController {
    protected final ServicosDesktop servicos;
    protected final Navegacao navegacao;

    TelaController(ServicosDesktop servicos, Navegacao navegacao) {
        this.servicos = servicos;
        this.navegacao = navegacao;
    }

    protected void acao(Evento evento) {
        try {
            evento.executar();
        } catch (Exception falha) {
            Mensagens.erro(navegacao.janela(), falha);
        }
    }

    @FunctionalInterface
    protected interface Evento {
        void executar() throws Exception;
    }
}
