package br.ufg.sate.desktop.dao;

import com.j256.ormlite.dao.Dao;
import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.SelectArg;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Operações compartilhadas pelos DAOs com chave global UUID. */
abstract class DaoBase<T> {
    final ConnectionSource fonte;
    final Dao<T, UUID> dao;

    DaoBase(ConnectionSource fonte, Class<T> tipo) throws SQLException {
        this.fonte = Objects.requireNonNull(fonte, "fonte");
        synchronized (fonte) {
            dao = DaoManager.createDao(fonte, tipo);
        }
    }

    /** Insere um registro mantendo sua identidade. */
    public void inserir(T entidade) throws SQLException {
        synchronized (fonte) {
            dao.create(validarEntidade(entidade));
        }
    }

    /** Consulta por chave ou retorna um Optional vazio. */
    public Optional<T> buscarPorId(UUID id) throws SQLException {
        synchronized (fonte) {
            return Optional.ofNullable(dao.queryForId(validarId(id)));
        }
    }

    /** Lista registros por UUID crescente. */
    public List<T> listar() throws SQLException {
        synchronized (fonte) {
            return dao.queryBuilder().orderBy("id", true).query();
        }
    }

    /** Retorna true quando um registro foi atualizado. */
    public boolean atualizar(T entidade) throws SQLException {
        synchronized (fonte) {
            return dao.update(validarEntidade(entidade)) == 1;
        }
    }

    /** Retorna true quando um registro foi excluído. Restrições do banco são propagadas. */
    public boolean excluir(UUID id) throws SQLException {
        synchronized (fonte) {
            return dao.deleteById(validarId(id)) == 1;
        }
    }

    List<T> listarPor(String coluna, Object valor) throws SQLException {
        synchronized (fonte) {
            QueryBuilder<T, UUID> consulta = dao.queryBuilder().orderBy("id", true);
            consulta.where().eq(coluna, new SelectArg(valor));
            return consulta.query();
        }
    }

    Optional<T> buscarUmPor(String coluna, Object valor) throws SQLException {
        synchronized (fonte) {
            QueryBuilder<T, UUID> consulta = dao.queryBuilder();
            consulta.where().eq(coluna, new SelectArg(valor));
            return Optional.ofNullable(consulta.queryForFirst());
        }
    }

    private T validarEntidade(T entidade) throws SQLException {
        if (entidade == null) {
            throw new IllegalArgumentException("A entidade é obrigatória.");
        }
        validarId(dao.extractId(entidade));
        return entidade;
    }

    static UUID validarId(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador é obrigatório.");
        }
        return id;
    }

    static String textoDaConsulta(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Informe um valor para a consulta.");
        }
        return texto.strip();
    }
}
