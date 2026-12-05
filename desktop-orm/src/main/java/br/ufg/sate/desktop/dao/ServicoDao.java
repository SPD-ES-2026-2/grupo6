package br.ufg.sate.desktop.dao;

import br.ufg.sate.desktop.model.Servico;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;

/** Persistência e consultas de servico. */
public final class ServicoDao extends DaoBase<Servico> {
    public ServicoDao(ConnectionSource fonte) throws SQLException {
        super(fonte, Servico.class);
    }

    /** Lista serviços com nome exatamente igual ao informado. */
    public List<Servico> buscarPorNome(String nome) throws SQLException {
        return listarPor("nome", textoDaConsulta(nome));
    }
}
