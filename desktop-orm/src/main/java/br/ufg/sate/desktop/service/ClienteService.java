package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.dao.ClienteDao;
import br.ufg.sate.desktop.model.Cliente;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Coordena o cadastro de clientes e a verificação de CPF. */
public final class ClienteService {
    private final ConnectionSource fonte;
    private final ClienteDao dao;

    public ClienteService(ConnectionSource fonte) throws SQLException {
        this.fonte = fonte;
        dao = new ClienteDao(fonte);
    }

    public Cliente cadastrar(String nome, String cpf, String telefone, String email) {
        return cadastrar(UUID.randomUUID(), nome, cpf, telefone, email);
    }

    public Cliente cadastrar(UUID id, String nome, String cpf, String telefone, String email) {
        return Operacoes.transacao(fonte, () -> {
            Cliente cliente = new Cliente(id, nome, cpf, telefone, email);
            conferirCpf(cliente);
            dao.inserir(cliente);
            return cliente;
        });
    }

    public Cliente atualizar(UUID id, String nome, String cpf, String telefone, String email) {
        return Operacoes.transacao(fonte, () -> {
            conferirAutoridade(id);
            Operacoes.exigir(dao.buscarPorId(id), "Cliente não encontrado.");
            Cliente cliente = new Cliente(id, nome, cpf, telefone, email);
            conferirCpf(cliente);
            Operacoes.exigirAlteracao(dao.atualizar(cliente), "Cliente não encontrado.");
            return cliente;
        });
    }

    public Optional<Cliente> buscarPorCpf(String cpf) {
        return Operacoes.executar(() -> dao.buscarPorCpf(cpf));
    }

    public Optional<Cliente> buscarPorId(UUID id) {
        return Operacoes.executar(() -> dao.buscarPorId(id));
    }

    public List<Cliente> listar() {
        return Operacoes.executar(dao::listar);
    }

    public List<Cliente> buscarPorNome(String nome) {
        return Operacoes.executar(() -> dao.buscarPorNome(nome));
    }


    public void excluir(UUID id) {
        Operacoes.executar(() -> {
            conferirAutoridade(id);
            Operacoes.exigirAlteracao(dao.excluir(id), "Cliente não encontrado.");
            return null;
        }, "Não é possível excluir um cliente vinculado a equipamentos.");
    }

    private void conferirAutoridade(UUID id) throws SQLException {
        if (id != null && dao.ehReplica(id)) {
            throw new ServicoException(ServicoException.Categoria.REGRA_NEGOCIO,
                    "O cadastro pertence à aplicação de origem.");
        }
    }

    private void conferirCpf(Cliente cliente) throws SQLException {
        var existente = dao.buscarPorCpf(cliente.getCpf());
        if (existente.isPresent() && !existente.get().equals(cliente)) {
            throw new ServicoException(ServicoException.Categoria.DUPLICADO, "Já existe um cliente com o CPF informado.");
        }
    }
}
