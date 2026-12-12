package br.ufg.sate.desktop.dao;

import br.ufg.sate.desktop.model.Equipamento;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/** Persistência e consultas de equipamento. */
public final class EquipamentoDao extends DaoBase<Equipamento> {
    public EquipamentoDao(ConnectionSource fonte) throws SQLException {
        super(fonte, Equipamento.class);
    }

    /** Lista os equipamentos do cliente. */
    public List<Equipamento> listarPorCliente(UUID clienteId) throws SQLException {
        return listarPor("cliente_id", validarId(clienteId));
    }

    /** Lista as correspondências exatas, pois o número de série não é uma chave global. */
    public List<Equipamento> buscarPorNumeroSerie(String numeroSerie) throws SQLException {
        return listarPor("numero_serie", textoDaConsulta(numeroSerie));
    }

    public boolean ehReplica(java.util.UUID id) throws java.sql.SQLException {
        synchronized (fonte) {
            return dao.queryRawValue("SELECT count(*) FROM sqlite_master WHERE name = 'integracao_replica'") != 0
                    && dao.queryRawValue("SELECT count(*) FROM integracao_replica WHERE tipo='EQUIPAMENTO' AND id=?",
                            id.toString()) != 0;
        }
    }
}
