package br.ufg.sate.api.repository;

import br.ufg.sate.api.model.OrdemServicoDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

/** Persistência da ordem com diagnóstico e itens no mesmo documento. */
public interface OrdemServicoRepository extends MongoRepository<OrdemServicoDocument, String> {}
