package br.ufg.sate.desktop.dao;

import br.ufg.sate.desktop.model.ItemOrdemServico;
import br.ufg.sate.desktop.persistence.Transacoes;
import com.j256.ormlite.support.ConnectionSource;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/** Persiste itens e mantém o total da ordem na mesma transação. */
public final class ItemOrdemServicoDao extends DaoBase<ItemOrdemServico> {
    public ItemOrdemServicoDao(ConnectionSource fonte) throws SQLException {
        super(fonte, ItemOrdemServico.class);
    }

    /** Lista itens da ordem preservando o valor unitário histórico. */
    public List<ItemOrdemServico> listarPorOrdem(UUID ordemId) throws SQLException {
        return listarPor("ordem_servico_id", validarId(ordemId));
    }

    /** Lista ocorrências de um serviço no histórico. */
    public List<ItemOrdemServico> listarPorServico(UUID servicoId) throws SQLException {
        return listarPor("servico_id", validarId(servicoId));
    }

    @Override
    public void inserir(ItemOrdemServico item) throws SQLException {
        validarItem(item);
        Transacoes.executar(fonte, () -> {
            UUID ordemId = item.getOrdemServico().getId();
            var ordens = new OrdemServicoDao(fonte);
            ordens.exigirComposicaoEditavel(ordemId);
            super.inserir(item);
            recalcularTotal(ordens, ordemId);
            return null;
        });
    }

    /** Atualiza a quantidade, preservando ordem, serviço e preço histórico. */
    @Override
    public boolean atualizar(ItemOrdemServico item) throws SQLException {
        validarItem(item);
        return Transacoes.executar(fonte, () -> {
            var registro = buscarPorId(item.getId());
            if (registro.isEmpty()) {
                return false;
            }
            ItemOrdemServico anterior = registro.get();
            if (!anterior.getOrdemServico().equals(item.getOrdemServico())
                    || !anterior.getServico().equals(item.getServico())
                    || anterior.getValorUnitario().compareTo(item.getValorUnitario()) != 0) {
                throw new SQLException("O vínculo e o preço histórico do item devem ser preservados.");
            }
            UUID ordemId = anterior.getOrdemServico().getId();
            var ordens = new OrdemServicoDao(fonte);
            ordens.exigirComposicaoEditavel(ordemId);
            boolean atualizado = super.atualizar(item);
            recalcularTotal(ordens, ordemId);
            return atualizado;
        });
    }

    @Override
    public boolean excluir(UUID id) throws SQLException {
        validarId(id);
        return Transacoes.executar(fonte, () -> {
            var item = buscarPorId(id);
            if (item.isEmpty()) {
                return false;
            }
            UUID ordemId = item.get().getOrdemServico().getId();
            var ordens = new OrdemServicoDao(fonte);
            ordens.exigirComposicaoEditavel(ordemId);
            boolean excluido = super.excluir(id);
            recalcularTotal(ordens, ordemId);
            return excluido;
        });
    }

    private static void validarItem(ItemOrdemServico item) {
        if (item == null) {
            throw new IllegalArgumentException("O item é obrigatório.");
        }
        validarId(item.getId());
    }

    private void recalcularTotal(OrdemServicoDao ordens, UUID ordemId) throws SQLException {
        BigDecimal total = listarPorOrdem(ordemId).stream()
                .map(ItemOrdemServico::calcularSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        ordens.atualizarTotal(ordemId, total);
    }
}
