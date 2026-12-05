package br.ufg.sate.desktop.dao;

import br.ufg.sate.desktop.model.Cliente;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Persistência e consultas de cliente. */
public final class ClienteDao extends DaoBase<Cliente> {
    public ClienteDao(ConnectionSource fonte) throws SQLException {
        super(fonte, Cliente.class);
    }

    /** Busca pelo CPF com ou sem máscara. */
    public Optional<Cliente> buscarPorCpf(String cpf) throws SQLException {
        return buscarUmPor("cpf", Cliente.normalizarCpf(cpf));
    }

    /** Lista clientes com nome exatamente igual ao informado. */
    public List<Cliente> buscarPorNome(String nome) throws SQLException {
        return listarPor("nome", textoDaConsulta(nome));
    }
}
