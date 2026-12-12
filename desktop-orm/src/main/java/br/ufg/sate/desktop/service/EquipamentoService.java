package br.ufg.sate.desktop.service;

import br.ufg.sate.desktop.dao.EquipamentoDao;
import br.ufg.sate.desktop.dao.ClienteDao;
import br.ufg.sate.desktop.dao.OrdemServicoDao;
import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.desktop.model.Equipamento;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Coordena os equipamentos e protege a associação com o histórico do cliente. */
public final class EquipamentoService {
    private final ConnectionSource fonte;
    private final EquipamentoDao dao;
    private final ClienteDao clientes;
    private final OrdemServicoDao ordens;

    public EquipamentoService(ConnectionSource fonte) throws SQLException {
        this.fonte = fonte;
        dao = new EquipamentoDao(fonte);
        clientes = new ClienteDao(fonte);
        ordens = new OrdemServicoDao(fonte);
    }

    public Equipamento cadastrar(UUID clienteId, String tipo, String marca, String modelo, String numeroSerie) {
        return cadastrar(UUID.randomUUID(), clienteId, tipo, marca, modelo, numeroSerie);
    }

    public Equipamento cadastrar(UUID id, UUID clienteId, String tipo, String marca, String modelo, String numeroSerie) {
        return Operacoes.transacao(fonte, () -> {
            Equipamento equipamento = new Equipamento(id, tipo, marca, modelo, numeroSerie, cliente(clienteId));
            dao.inserir(equipamento);
            return equipamento;
        });
    }

    public Equipamento atualizar(UUID id, UUID clienteId, String tipo, String marca, String modelo, String numeroSerie) {
        return Operacoes.transacao(fonte, () -> {
            conferirAutoridade(id);
            Equipamento atual = Operacoes.exigir(dao.buscarPorId(id), "Equipamento não encontrado.");
            Cliente destino = cliente(clienteId);
            if (!destino.equals(atual.getCliente()) && !ordens.listarPorEquipamento(id).isEmpty()) {
                throw new ServicoException(ServicoException.Categoria.REGRA_NEGOCIO,
                        "Não é possível transferir um equipamento que possui ordens de serviço.");
            }
            Equipamento equipamento = new Equipamento(id, tipo, marca, modelo, numeroSerie, destino);
            Operacoes.exigirAlteracao(dao.atualizar(equipamento), "Equipamento não encontrado.");
            return equipamento;
        });
    }

    public List<Equipamento> listarPorCliente(UUID clienteId) {
        return Operacoes.executar(() -> dao.listarPorCliente(clienteId));
    }

    public Optional<Equipamento> buscarPorId(UUID id) {
        return Operacoes.executar(() -> dao.buscarPorId(id));
    }

    public List<Equipamento> listar() {
        return Operacoes.executar(dao::listar);
    }

    public List<Equipamento> buscarPorNumeroSerie(String numeroSerie) {
        return Operacoes.executar(() -> dao.buscarPorNumeroSerie(numeroSerie));
    }


    public void excluir(UUID id) {
        Operacoes.executar(() -> {
            conferirAutoridade(id);
            Operacoes.exigirAlteracao(dao.excluir(id), "Equipamento não encontrado.");
            return null;
        }, "Não é possível excluir um equipamento vinculado a uma ordem de serviço.");
    }

    private void conferirAutoridade(UUID id) throws SQLException {
        if (id != null && dao.ehReplica(id)) {
            throw new ServicoException(ServicoException.Categoria.REGRA_NEGOCIO,
                    "O equipamento pertence à aplicação de origem.");
        }
    }

    private Cliente cliente(UUID id) throws SQLException {
        return Operacoes.exigir(clientes.buscarPorId(id), "Cliente não encontrado.");
    }
}
