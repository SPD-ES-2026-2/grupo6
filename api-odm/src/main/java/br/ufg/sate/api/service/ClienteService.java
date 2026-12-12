package br.ufg.sate.api.service;

import br.ufg.sate.api.dto.CadastroCliente;
import br.ufg.sate.api.exception.RecursoAusente;
import br.ufg.sate.api.model.ClienteDocument;
import br.ufg.sate.api.model.Valores;
import br.ufg.sate.api.repository.ClienteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Cadastro e consulta de clientes na base documental. */
@Service
public class ClienteService {

    private static final Sort ORDEM = Sort.by("nome", "id");

    private final ClienteRepository clientes;
    private IntegracaoClientesMongo integracao;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void configurarIntegracao(IntegracaoClientesMongo integracao) {
        this.integracao = integracao;
    }

    public ClienteService(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    public ClienteDocument cadastrar(CadastroCliente dados) {
        var cliente = new ClienteDocument(UUID.randomUUID().toString(), dados.nome(), dados.cpf(),
                dados.telefone(), dados.email());
        return integracao == null ? clientes.insert(cliente) : integracao.cadastrar(cliente);
    }

    public ClienteDocument consultar(String id) {
        return clientes.findById(Valores.uuid(id))
                .orElseThrow(() -> new RecursoAusente("Cliente não encontrado."));
    }

    public List<ClienteDocument> listar(String cpf, String nome) {
        if (cpf != null) {
            String nomeNormalizado = nome == null ? null : Valores.texto(nome).toLowerCase(Locale.ROOT);
            return clientes.findByCpf(Valores.cpf(cpf)).stream()
                    .filter(cliente -> nomeNormalizado == null
                            || cliente.nome().toLowerCase(Locale.ROOT).contains(nomeNormalizado))
                    .toList();
        }
        return nome == null ? clientes.findAll(ORDEM)
                : clientes.findByNomeContainingIgnoreCase(Valores.texto(nome), ORDEM);
    }
}
