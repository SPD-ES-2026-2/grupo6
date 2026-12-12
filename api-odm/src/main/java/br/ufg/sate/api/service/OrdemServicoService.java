package br.ufg.sate.api.service;

import br.ufg.sate.api.dto.SolicitacaoAssistencia;
import br.ufg.sate.api.exception.RecursoAusente;
import br.ufg.sate.api.model.EquipamentoDocument;
import br.ufg.sate.api.model.OrdemServicoDocument;
import br.ufg.sate.api.model.StatusOrdemServico;
import br.ufg.sate.api.model.Valores;
import br.ufg.sate.api.repository.OrdemServicoConsultas;
import br.ufg.sate.api.repository.OrdemServicoRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Abre solicitações e consulta os dados técnicos que já constam na ordem. */
@Service
public class OrdemServicoService {

    private final OrdemServicoRepository ordens;
    private IntegracaoClientesMongo integracao;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void configurarIntegracao(IntegracaoClientesMongo integracao) {
        this.integracao = integracao;
    }
    private final OrdemServicoConsultas consultas;
    private final EquipamentoService equipamentos;
    private final ClienteService clientes;
    private final Clock relogio;

    public OrdemServicoService(OrdemServicoRepository ordens, OrdemServicoConsultas consultas,
                               EquipamentoService equipamentos, ClienteService clientes, Clock relogio) {
        this.ordens = ordens;
        this.consultas = consultas;
        this.equipamentos = equipamentos;
        this.clientes = clientes;
        this.relogio = relogio;
    }

    public OrdemServicoDocument abrir(SolicitacaoAssistencia dados) {
        EquipamentoDocument equipamento = equipamentos.consultar(dados.equipamentoId());
        clientes.consultar(equipamento.clienteId());
        var modelo = new OrdemServicoDocument(UUID.randomUUID().toString(), equipamento.id(), null,
                relogio.instant(), null, dados.descricaoProblema(), StatusOrdemServico.ABERTA,
                BigDecimal.ZERO, null, List.of());
        return integracao == null ? ordens.insert(modelo)
                : integracao.cadastrar(br.ufg.sate.integrador.Evento.Tipo.ORDEM, modelo);
    }

    public OrdemServicoDocument consultar(String id) {
        return ordens.findById(Valores.uuid(id))
                .orElseThrow(() -> new RecursoAusente("Ordem de serviço não encontrada."));
    }

    public List<OrdemServicoDocument> listar(String clienteId, String equipamentoId, String tecnicoId,
                                             StatusOrdemServico status) {
        String idCliente = clienteId == null ? null : Valores.uuid(clienteId);
        String idEquipamento = equipamentoId == null ? null : Valores.uuid(equipamentoId);
        String idTecnico = tecnicoId == null ? null : Valores.uuid(tecnicoId);
        Collection<String> ids = null;
        if (idCliente != null) {
            ids = equipamentos.listar(idCliente, null).stream().map(EquipamentoDocument::id)
                    .filter(id -> idEquipamento == null || id.equals(idEquipamento)).toList();
        } else if (idEquipamento != null) {
            ids = List.of(idEquipamento);
        }
        return consultas.listar(ids, idTecnico, status);
    }

    public List<OrdemServicoDocument> historico(String equipamentoId) {
        return consultas.listar(List.of(equipamentos.consultar(equipamentoId).id()), null, null);
    }
}
