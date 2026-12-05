package br.ufg.sate.api.repository;

import br.ufg.sate.api.model.ClienteDocument;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends MongoRepository<ClienteDocument, String> {
    Optional<ClienteDocument> findByCpf(String cpf);
    List<ClienteDocument> findByNomeContainingIgnoreCase(String nome, Sort sort);
}
