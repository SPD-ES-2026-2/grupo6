package br.ufg.sate.desktop.dao;

import br.ufg.sate.desktop.model.Diagnostico;
import br.ufg.sate.desktop.persistence.Transacoes;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/** Persiste o diagnóstico opcional de uma ordem. */
public final class DiagnosticoDao extends DaoBase<Diagnostico> {
    public DiagnosticoDao(ConnectionSource fonte) throws SQLException {
        super(fonte, Diagnostico.class);
    }

    /** Busca o único diagnóstico referenciado pela ordem. */
    public Optional<Diagnostico> buscarPorOrdem(UUID ordemId) throws SQLException {
        return buscarUmPor("ordem_servico_id", validarId(ordemId));
    }

    @Override
    public void inserir(Diagnostico diagnostico) throws SQLException {
        validarDiagnostico(diagnostico);
        Transacoes.executar(fonte, () -> {
            exigirEdicao(diagnostico);
            super.inserir(diagnostico);
            return null;
        });
    }

    @Override
    public boolean atualizar(Diagnostico diagnostico) throws SQLException {
        validarDiagnostico(diagnostico);
        return Transacoes.executar(fonte, () -> {
            var atual = buscarPorId(diagnostico.getId());
            if (atual.isEmpty()) {
                return false;
            }
            if (!atual.get().getOrdemServico().equals(diagnostico.getOrdemServico())) {
                throw new SQLException("A ordem vinculada ao diagnóstico não pode ser substituída.");
            }
            exigirEdicao(diagnostico);
            return super.atualizar(diagnostico);
        });
    }

    @Override
    public boolean excluir(UUID id) throws SQLException {
        validarId(id);
        return Transacoes.executar(fonte, () -> {
            var atual = buscarPorId(id);
            if (atual.isEmpty()) {
                return false;
            }
            exigirEdicao(atual.get());
            return super.excluir(id);
        });
    }

    private void exigirEdicao(Diagnostico diagnostico) throws SQLException {
        new OrdemServicoDao(fonte).exigirComposicaoEditavel(diagnostico.getOrdemServico().getId());
    }

    private static void validarDiagnostico(Diagnostico diagnostico) {
        if (diagnostico == null) {
            throw new IllegalArgumentException("O diagnóstico é obrigatório.");
        }
        validarId(diagnostico.getId());
    }
}
