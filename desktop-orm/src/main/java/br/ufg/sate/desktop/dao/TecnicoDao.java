package br.ufg.sate.desktop.dao;

import br.ufg.sate.desktop.model.Tecnico;
import com.j256.ormlite.support.ConnectionSource;
import java.sql.SQLException;
import java.util.List;

/** Persistência e consultas de tecnico. */
public final class TecnicoDao extends DaoBase<Tecnico> {
    public TecnicoDao(ConnectionSource fonte) throws SQLException {
        super(fonte, Tecnico.class);
    }

    /** Lista técnicos com nome exatamente igual ao informado. */
    public List<Tecnico> buscarPorNome(String nome) throws SQLException {
        return listarPor("nome", textoDaConsulta(nome));
    }

    /** Lista técnicos com especialidade exatamente igual à informada. */
    public List<Tecnico> buscarPorEspecialidade(String especialidade) throws SQLException {
        return listarPor("especialidade", textoDaConsulta(especialidade));
    }
}
