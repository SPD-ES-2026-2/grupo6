package br.ufg.sate.desktop.model;

/** Estados persistidos pelo nome e transições do fluxo de atendimento. */
public enum StatusOrdemServico {
    /** Atendimento aberto. */
    ABERTA,
    /** Diagnóstico em elaboração. */
    EM_DIAGNOSTICO,
    /** Orçamento encaminhado para aprovação. */
    AGUARDANDO_APROVACAO,
    /** Orçamento aprovado e atendimento em manutenção. */
    EM_MANUTENCAO,
    /** Manutenção concluída com data registrada. */
    CONCLUIDA,
    /** Atendimento entregue. */
    ENTREGUE,
    /** Atendimento cancelado antes da manutenção. */
    CANCELADA;

    /** Indica se o destino é vizinho no fluxo de atendimento. */
    public boolean permite(StatusOrdemServico destino) {
        return switch (this) {
            case ABERTA -> destino == EM_DIAGNOSTICO || destino == CANCELADA;
            case EM_DIAGNOSTICO -> destino == AGUARDANDO_APROVACAO || destino == CANCELADA;
            case AGUARDANDO_APROVACAO -> destino == EM_MANUTENCAO || destino == CANCELADA;
            case EM_MANUTENCAO -> destino == CONCLUIDA;
            case CONCLUIDA -> destino == ENTREGUE;
            case ENTREGUE, CANCELADA -> false;
        };
    }

    /** A composição permanece editável somente antes da aprovação ou do encerramento. */
    public boolean permiteEditarComposicao() {
        return switch (this) {
            case ABERTA, EM_DIAGNOSTICO, AGUARDANDO_APROVACAO -> true;
            case EM_MANUTENCAO, CONCLUIDA, ENTREGUE, CANCELADA -> false;
        };
    }

    boolean terminal() {
        return this == ENTREGUE || this == CANCELADA;
    }
}
