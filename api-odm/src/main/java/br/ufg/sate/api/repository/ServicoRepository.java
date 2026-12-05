package br.ufg.sate.api.repository;

import br.ufg.sate.api.model.ServicoDocument;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface ServicoRepository extends MongoRepository<ServicoDocument, String> {
    List<ServicoDocument> findByNomeContainingIgnoreCase(String nome, Sort sort);
}
