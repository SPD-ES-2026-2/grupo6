package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.dao.ServicoDao;
import br.ufg.sate.desktop.model.Servico;
import com.j256.ormlite.support.ConnectionSource;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Gerencia o catálogo sem alterar preços unitários históricos. */
public final class ServicoService {
    private final ConnectionSource fonte;
    private final ServicoDao dao;

    public ServicoService(ConnectionSource fonte) throws SQLException {
        this.fonte = fonte;
        dao = new ServicoDao(fonte);
    }

    public Servico cadastrar(String nome, String descricao, BigDecimal valorBase) {
        return cadastrar(UUID.randomUUID(), nome, descricao, valorBase);
    }

    public Servico cadastrar(UUID id, String nome, String descricao, BigDecimal valorBase) {
        return Operacoes.executar(() -> {
            Servico servico = new Servico(id, nome, descricao, valorBase);
            dao.inserir(servico);
            return servico;
        });
    }

    public Servico atualizar(UUID id, String descricao, BigDecimal valorBase) {
        return Operacoes.transacao(fonte, () -> {
            Servico atual = Operacoes.exigir(dao.buscarPorId(id), "Serviço não encontrado.");
            Servico servico = new Servico(id, atual.getNome(), descricao, valorBase);
            Operacoes.exigirAlteracao(dao.atualizar(servico), "Serviço não encontrado.");
            return servico;
        });
    }

    public Optional<Servico> buscarPorId(UUID id) {
        return Operacoes.executar(() -> dao.buscarPorId(id));
    }

    public List<Servico> listar() {
        return Operacoes.executar(dao::listar);
    }

    public List<Servico> buscarPorNome(String nome) {
        return Operacoes.executar(() -> dao.buscarPorNome(nome));
    }


    public void excluir(UUID id) {
        Operacoes.executar(() -> {
            Operacoes.exigirAlteracao(dao.excluir(id), "Serviço não encontrado.");
            return null;
        }, "Não é possível excluir um serviço vinculado a um item de ordem.");
    }
}
