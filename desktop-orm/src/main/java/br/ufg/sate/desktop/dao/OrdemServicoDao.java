package br.ufg.sate.desktop.dao;

import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.desktop.model.Diagnostico;
import br.ufg.sate.desktop.model.Equipamento;
import br.ufg.sate.desktop.model.ItemOrdemServico;
import br.ufg.sate.desktop.model.OrdemServico;
import br.ufg.sate.desktop.model.Servico;
import br.ufg.sate.desktop.model.StatusOrdemServico;
import br.ufg.sate.desktop.model.Tecnico;
import br.ufg.sate.desktop.persistence.Transacoes;
import br.ufg.sate.desktop.persistence.converter.CentavosPersister;
import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.SelectArg;
import com.j256.ormlite.support.ConnectionSource;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Persiste a ordem e oferece consultas básicas e com composição carregada. */
public final class OrdemServicoDao extends DaoBase<OrdemServico> {
    public OrdemServicoDao(ConnectionSource fonte) throws SQLException {
        super(fonte, OrdemServico.class);
    }

    @Override
    public void inserir(OrdemServico ordem) throws SQLException {
        validarOrdem(ordem);
        if (ordem.getStatus() != StatusOrdemServico.ABERTA || ordem.getValorTotal().signum() != 0) {
            throw new IllegalArgumentException("Persista a ordem aberta antes dos itens e das transições.");
        }
        super.inserir(ordem);
    }

    @Override
    public boolean atualizar(OrdemServico ordem) throws SQLException {
        validarOrdem(ordem);
        return Transacoes.executar(fonte, () -> {
            var registro = buscarPorId(ordem.getId());
            if (registro.isEmpty()) {
                return false;
            }
            OrdemServico atual = registro.get();
            boolean alterouRelato = !atual.getEquipamento().equals(ordem.getEquipamento())
                    || !atual.getDataAbertura().equals(ordem.getDataAbertura())
                    || !atual.getDescricaoProblema().equals(ordem.getDescricaoProblema());
            if (alterouRelato || atual.getValorTotal().compareTo(ordem.getValorTotal()) != 0) {
                throw new SQLException("A atualização diverge do cadastro ou da composição persistida da ordem.");
            }
            if (atual.getStatus() != ordem.getStatus() && !atual.getStatus().permite(ordem.getStatus())) {
                throw new SQLException("A situação da ordem diverge do fluxo persistido.");
            }
            if ((atual.getStatus() == StatusOrdemServico.ENTREGUE || atual.getStatus() == StatusOrdemServico.CANCELADA)
                    && !Objects.equals(atual.getTecnico(), ordem.getTecnico())) {
                throw new SQLException("A ordem encerrada não permite alterar o técnico.");
            }
            if (atual.getDataConclusao() != null && !atual.getDataConclusao().equals(ordem.getDataConclusao())) {
                throw new SQLException("A data de conclusão já registrada deve ser preservada.");
            }
            return super.atualizar(ordem);
        });
    }

    /** Exclui uma ordem ainda aberta se nenhuma referência histórica a impedir. */
    @Override
    public boolean excluir(UUID id) throws SQLException {
        validarId(id);
        return Transacoes.executar(fonte, () -> {
            var ordem = buscarPorId(id);
            if (ordem.isEmpty()) {
                return false;
            }
            if (ordem.get().getStatus() != StatusOrdemServico.ABERTA) {
                throw new SQLException("Somente ordens abertas podem ser excluídas.");
            }
            return super.excluir(id);
        });
    }

    /** Lista ordens do equipamento, das mais recentes às mais antigas. */
    public List<OrdemServico> listarPorEquipamento(UUID equipamentoId) throws SQLException {
        return listarFiltradas("equipamento_id", validarId(equipamentoId));
    }

    /** Lista todas as ordens dos equipamentos do cliente. */
    public List<OrdemServico> listarPorCliente(UUID clienteId) throws SQLException {
        synchronized (fonte) {
            Dao<Equipamento, UUID> daoEquipamentos = DaoManager.createDao(fonte, Equipamento.class);
            var equipamentos = daoEquipamentos.queryBuilder().selectColumns("id");
            equipamentos.where().eq("cliente_id", new SelectArg(validarId(clienteId)));
            var consulta = ordenada();
            consulta.where().in("equipamento_id", equipamentos);
            return consulta.query();
        }
    }

    /** Lista ordens por técnico. */
    public List<OrdemServico> listarPorTecnico(UUID tecnicoId) throws SQLException {
        return listarFiltradas("tecnico_id", validarId(tecnicoId));
    }

    /** Lista ordens com o estado indicado. */
    public List<OrdemServico> listarPorStatus(StatusOrdemServico status) throws SQLException {
        if (status == null) {
            throw new IllegalArgumentException("O estado é obrigatório.");
        }
        return listarFiltradas("status", status);
    }

    /** Retorna a cronologia dos atendimentos do equipamento, incluindo ordens abertas. */
    public List<OrdemServico> historicoPorEquipamento(UUID equipamentoId) throws SQLException {
        return listarPorEquipamento(equipamentoId);
    }

    /** Carrega uma visão consistente da ordem, suas referências, diagnóstico e itens. */
    public Optional<OrdemServico> buscarCompleta(UUID id) throws SQLException {
        validarId(id);
        return Transacoes.executar(fonte, () -> {
            var registro = buscarPorId(id);
            if (registro.isEmpty()) {
                return Optional.empty();
            }
            OrdemServico ordem = registro.get();
            atualizarReferencia(Equipamento.class, ordem.getEquipamento());
            atualizarReferencia(Cliente.class, ordem.getEquipamento().getCliente());
            if (ordem.getTecnico() != null) {
                atualizarReferencia(Tecnico.class, ordem.getTecnico());
            }

            List<ItemOrdemServico> itens = carregarItens(ordem);
            var diagnostico = new DiagnosticoDao(fonte).buscarPorOrdem(id)
                    .map(d -> new Diagnostico(d.getId(), ordem, d.getDescricao(), d.getDataDiagnostico()))
                    .orElse(null);
            ordem.carregarComposicao(itens, diagnostico);
            return registro;
        });
    }

    private List<ItemOrdemServico> carregarItens(OrdemServico ordem) throws SQLException {
        List<ItemOrdemServico> itens = new ArrayList<>();
        Map<UUID, Servico> catalogo = new HashMap<>();
        for (ItemOrdemServico item : new ItemOrdemServicoDao(fonte).listarPorOrdem(ordem.getId())) {
            UUID servicoId = item.getServico().getId();
            Servico servico = catalogo.get(servicoId);
            if (servico == null) {
                servico = item.getServico();
                atualizarReferencia(Servico.class, servico);
                catalogo.put(servicoId, servico);
            }
            itens.add(new ItemOrdemServico(item.getId(), ordem, servico, item.getQuantidade(), item.getValorUnitario()));
        }
        return itens;
    }

    private <T> void atualizarReferencia(Class<T> tipo, T entidade) throws SQLException {
        Dao<T, UUID> referencia = DaoManager.createDao(fonte, tipo);
        if (referencia.refresh(entidade) != 1) {
            throw new SQLException("Referência ausente ao carregar a ordem: " + tipo.getSimpleName());
        }
    }

    private List<OrdemServico> listarFiltradas(String coluna, Object valor) throws SQLException {
        synchronized (fonte) {
            var consulta = ordenada();
            consulta.where().eq(coluna, new SelectArg(valor));
            return consulta.query();
        }
    }

    private QueryBuilder<OrdemServico, UUID> ordenada() {
        return dao.queryBuilder().orderBy("data_abertura", false).orderBy("id", true);
    }

    void exigirComposicaoEditavel(UUID ordemId) throws SQLException {
        var ordem = buscarPorId(ordemId);
        // A FK rejeita novas associações a ordens inexistentes.
        if (ordem.isPresent()) {
            var status = ordem.get().getStatus();
            if (status == StatusOrdemServico.ENTREGUE || status == StatusOrdemServico.CANCELADA) {
                throw new SQLException("A composição de uma ordem encerrada não pode ser alterada.");
            }
        }
    }

    void atualizarTotal(UUID ordemId, BigDecimal total) throws SQLException {
        var alteracao = dao.updateBuilder();
        alteracao.updateColumnValue("valor_total", CentavosPersister.normalizar(total));
        alteracao.where().idEq(ordemId);
        if (alteracao.update() != 1) {
            throw new SQLException("Não foi possível atualizar o total da ordem.");
        }
    }

    private static void validarOrdem(OrdemServico ordem) {
        if (ordem == null) {
            throw new IllegalArgumentException("A ordem é obrigatória.");
        }
        validarId(ordem.getId());
    }
}
