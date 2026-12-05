package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.model.OrdemServico;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Composição imutável exibida ao cliente para aprovação, sem persistência própria. */
public record OrcamentoApresentado(UUID ordemId, DiagnosticoResumo diagnostico,
                                  List<ItemResumo> itens, BigDecimal valorTotal) {
    public OrcamentoApresentado {
        itens = List.copyOf(itens);
    }

    public record DiagnosticoResumo(UUID id, String descricao) {
    }

    public record ItemResumo(UUID id, UUID servicoId, String nomeServico, int quantidade, BigDecimal valorUnitario) {
    }

    static OrcamentoApresentado daOrdem(OrdemServico ordem) {
        var diagnostico = ordem.getDiagnostico();
        var resumo = diagnostico == null ? null : new DiagnosticoResumo(diagnostico.getId(), diagnostico.getDescricao());
        var itens = ordem.getItens().stream()
                .map(item -> new ItemResumo(item.getId(), item.getServico().getId(), item.getServico().getNome(),
                        item.getQuantidade(), item.getValorUnitario()))
                .toList();
        return new OrcamentoApresentado(ordem.getId(), resumo, itens, ordem.getValorTotal());
    }
}
