package br.ufg.sate.api.repository;

import br.ufg.sate.api.model.EquipamentoDocument;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

/** Acesso aos equipamentos e aos filtros por proprietário e número de série. */
public interface EquipamentoRepository extends MongoRepository<EquipamentoDocument, String> {
    List<EquipamentoDocument> findByClienteId(String clienteId, Sort sort);
    List<EquipamentoDocument> findByNumeroSerie(String numeroSerie, Sort sort);
    List<EquipamentoDocument> findByClienteIdAndNumeroSerie(String clienteId, String numeroSerie, Sort sort);
}
