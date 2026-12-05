package br.ufg.sate.api.repository;

import br.ufg.sate.api.model.TecnicoDocument;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface TecnicoRepository extends MongoRepository<TecnicoDocument, String> {
    List<TecnicoDocument> findByNomeContainingIgnoreCase(String nome, Sort sort);
    List<TecnicoDocument> findByEspecialidadeContainingIgnoreCase(String especialidade, Sort sort);
    List<TecnicoDocument> findByNomeContainingIgnoreCaseAndEspecialidadeContainingIgnoreCase(
            String nome, String especialidade, Sort sort);
}
