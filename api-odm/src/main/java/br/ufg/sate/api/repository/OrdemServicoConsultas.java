package br.ufg.sate.api.repository;

import br.ufg.sate.api.model.OrdemServicoDocument;
import br.ufg.sate.api.model.StatusOrdemServico;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.List;

/** Consulta ordens por filtros combinados e ordena das mais recentes para as mais antigas. */
@Repository
public class OrdemServicoConsultas {

    private final MongoTemplate mongo;

    public OrdemServicoConsultas(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    /** Um conjunto vazio de equipamentos produz um resultado vazio. */
    public List<OrdemServicoDocument> listar(Collection<String> equipamentos, String tecnicoId,
                                             StatusOrdemServico status) {
        if (equipamentos != null && equipamentos.isEmpty()) {
            return List.of();
        }
        Query consulta = new Query().with(Sort.by(Sort.Order.desc("dataAbertura"), Sort.Order.asc("id")));
        if (equipamentos != null) {
            consulta.addCriteria(Criteria.where("equipamentoId").in(equipamentos));
        }
        if (tecnicoId != null) {
            consulta.addCriteria(Criteria.where("tecnicoId").is(tecnicoId));
        }
        if (status != null) {
            consulta.addCriteria(Criteria.where("status").is(status));
        }
        return mongo.find(consulta, OrdemServicoDocument.class);
    }
}
