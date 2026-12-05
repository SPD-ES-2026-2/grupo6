package br.ufg.sate.desktop.util;

import br.ufg.sate.desktop.model.StatusOrdemServico;
import static br.ufg.sate.desktop.model.StatusOrdemServico.*;

/** Disponibilidade visual das ações. O serviço revalida cada operação. */
public record AcoesOrdem(boolean atribuir, boolean iniciar, boolean diagnostico,
                         boolean editarItens, boolean apresentar, boolean aprovar,
                         boolean concluir, boolean entregar, boolean cancelar) {
    public static AcoesOrdem de(StatusOrdemServico estado) {
        return new AcoesOrdem(estado != ENTREGUE && estado != CANCELADA,
                estado.permite(EM_DIAGNOSTICO),
                estado == EM_DIAGNOSTICO || estado == AGUARDANDO_APROVACAO,
                estado.permiteEditarComposicao(), estado.permite(AGUARDANDO_APROVACAO),
                estado.permite(EM_MANUTENCAO), estado.permite(CONCLUIDA),
                estado.permite(ENTREGUE), estado.permite(CANCELADA));
    }
}
