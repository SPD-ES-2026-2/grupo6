package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.dao.TecnicoDao;
import br.ufg.sate.desktop.model.Tecnico;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Gerencia técnicos, preservando os vínculos de atendimento. */
public final class TecnicoService {
    private final TecnicoDao dao;

    public TecnicoService(ConnectionSource fonte) throws SQLException {
        dao = new TecnicoDao(fonte);
    }

    public Tecnico cadastrar(String nome, String especialidade, String telefone, String email) {
        return cadastrar(UUID.randomUUID(), nome, especialidade, telefone, email);
    }

    public Tecnico cadastrar(UUID id, String nome, String especialidade, String telefone, String email) {
        return Operacoes.executar(() -> {
            Tecnico tecnico = new Tecnico(id, nome, especialidade, telefone, email);
            dao.inserir(tecnico);
            return tecnico;
        });
    }

    public Tecnico atualizar(UUID id, String nome, String especialidade, String telefone, String email) {
        return Operacoes.executar(() -> {
            Tecnico tecnico = new Tecnico(id, nome, especialidade, telefone, email);
            Operacoes.exigirAlteracao(dao.atualizar(tecnico), "Técnico não encontrado.");
            return tecnico;
        });
    }

    public Optional<Tecnico> buscarPorId(UUID id) {
        return Operacoes.executar(() -> dao.buscarPorId(id));
    }

    public List<Tecnico> listar() {
        return Operacoes.executar(dao::listar);
    }

    public List<Tecnico> buscarPorNome(String nome) {
        return Operacoes.executar(() -> dao.buscarPorNome(nome));
    }

    public List<Tecnico> buscarPorEspecialidade(String especialidade) {
        return Operacoes.executar(() -> dao.buscarPorEspecialidade(especialidade));
    }


    public void excluir(UUID id) {
        Operacoes.executar(() -> {
            Operacoes.exigirAlteracao(dao.excluir(id), "Técnico não encontrado.");
            return null;
        }, "Não é possível excluir um técnico vinculado a uma ordem de serviço.");
    }
}
