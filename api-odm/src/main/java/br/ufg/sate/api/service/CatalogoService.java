package br.ufg.sate.api.service;

import br.ufg.sate.api.exception.RecursoAusente;
import br.ufg.sate.api.model.ServicoDocument;
import br.ufg.sate.api.model.TecnicoDocument;
import br.ufg.sate.api.model.Valores;
import br.ufg.sate.api.repository.ServicoRepository;
import br.ufg.sate.api.repository.TecnicoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.util.List;

/** Consultas aos cadastros mantidos sob autoridade do Desktop. */
@Service
public class CatalogoService {

    private static final Sort ORDEM = Sort.by("nome", "id");

    private final TecnicoRepository tecnicos;
    private final ServicoRepository servicos;

    public CatalogoService(TecnicoRepository tecnicos, ServicoRepository servicos) {
        this.tecnicos = tecnicos;
        this.servicos = servicos;
    }

    public TecnicoDocument tecnico(String id) {
        return tecnicos.findById(Valores.uuid(id))
                .orElseThrow(() -> new RecursoAusente("Técnico não encontrado."));
    }

    public List<TecnicoDocument> tecnicos(String nome, String especialidade) {
        if (nome != null && especialidade != null) {
            return tecnicos.findByNomeContainingIgnoreCaseAndEspecialidadeContainingIgnoreCase(
                    Valores.texto(nome), Valores.texto(especialidade), ORDEM);
        }
        if (nome != null) {
            return tecnicos.findByNomeContainingIgnoreCase(Valores.texto(nome), ORDEM);
        }
        return especialidade == null ? tecnicos.findAll(ORDEM)
                : tecnicos.findByEspecialidadeContainingIgnoreCase(Valores.texto(especialidade), ORDEM);
    }

    public ServicoDocument servico(String id) {
        return servicos.findById(Valores.uuid(id))
                .orElseThrow(() -> new RecursoAusente("Serviço não encontrado."));
    }

    public List<ServicoDocument> servicos(String nome) {
        return nome == null ? servicos.findAll(ORDEM)
                : servicos.findByNomeContainingIgnoreCase(Valores.texto(nome), ORDEM);
    }
}
