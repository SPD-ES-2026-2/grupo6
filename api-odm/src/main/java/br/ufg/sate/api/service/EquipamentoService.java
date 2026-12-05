package br.ufg.sate.api.service;

import br.ufg.sate.api.dto.CadastroEquipamento;
import br.ufg.sate.api.exception.RecursoAusente;
import br.ufg.sate.api.model.EquipamentoDocument;
import br.ufg.sate.api.model.Valores;
import br.ufg.sate.api.repository.EquipamentoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;

/** Cadastro de equipamentos e consulta por proprietário ou série. */
@Service
public class EquipamentoService {

    private static final Sort ORDEM = Sort.by("tipo", "marca", "modelo", "id");

    private final EquipamentoRepository equipamentos;
    private final ClienteService clientes;

    public EquipamentoService(EquipamentoRepository equipamentos, ClienteService clientes) {
        this.equipamentos = equipamentos;
        this.clientes = clientes;
    }

    public EquipamentoDocument cadastrar(CadastroEquipamento dados) {
        String clienteId = clientes.consultar(dados.clienteId()).id();
        return equipamentos.insert(new EquipamentoDocument(UUID.randomUUID().toString(), dados.tipo(),
                dados.marca(), dados.modelo(), dados.numeroSerie(), clienteId));
    }

    public EquipamentoDocument consultar(String id) {
        return equipamentos.findById(Valores.uuid(id))
                .orElseThrow(() -> new RecursoAusente("Equipamento não encontrado."));
    }

    public List<EquipamentoDocument> listar(String clienteId, String numeroSerie) {
        if (clienteId != null) {
            String id = Valores.uuid(clienteId);
            return numeroSerie == null ? equipamentos.findByClienteId(id, ORDEM)
                    : equipamentos.findByClienteIdAndNumeroSerie(id, Valores.texto(numeroSerie), ORDEM);
        }
        return numeroSerie == null ? equipamentos.findAll(ORDEM)
                : equipamentos.findByNumeroSerie(Valores.texto(numeroSerie), ORDEM);
    }
}
