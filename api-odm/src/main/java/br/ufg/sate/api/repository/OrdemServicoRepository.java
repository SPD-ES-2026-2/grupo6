package br.ufg.sate.api.repository;

import br.ufg.sate.api.model.OrdemServicoDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface OrdemServicoRepository extends MongoRepository<OrdemServicoDocument, String> {}
