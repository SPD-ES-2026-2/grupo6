package br.ufg.sate.api.service;

import br.ufg.sate.api.dto.CadastroEquipamento;
import br.ufg.sate.api.dto.SolicitacaoAssistencia;
import br.ufg.sate.api.exception.RecursoAusente;
import br.ufg.sate.api.model.EquipamentoDocument;
import br.ufg.sate.api.model.StatusOrdemServico;
import br.ufg.sate.api.repository.EquipamentoRepository;
import br.ufg.sate.api.repository.OrdemServicoConsultas;
import br.ufg.sate.api.repository.OrdemServicoRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CasosDeUsoTest {

    private final String clienteId = UUID.randomUUID().toString();
    private final String equipamentoId = UUID.randomUUID().toString();
    private final ClienteService clientes = mock(ClienteService.class);
    private final EquipamentoService equipamentos = mock(EquipamentoService.class);
    private final OrdemServicoRepository ordens = mock(OrdemServicoRepository.class);
    private final Clock relogio = Clock.fixed(Instant.parse("2026-07-16T12:00:00Z"), ZoneOffset.UTC);
    private final OrdemServicoService atendimento = new OrdemServicoService(ordens,
            mock(OrdemServicoConsultas.class), equipamentos, clientes, relogio);

    @Test
    void abreOrdemComEstadoEComposicaoControladosPelaApi() {
        var equipamento = equipamentoExistente();
        when(ordens.insert(any(br.ufg.sate.api.model.OrdemServicoDocument.class)))
                .thenAnswer(chamada -> chamada.getArgument(0));

        var ordem = atendimento.abrir(new SolicitacaoAssistencia(equipamento.id(), " Não liga "));

        assertThat(ordem.id()).isEqualTo(UUID.fromString(ordem.id()).toString());
        assertThat(ordem.status()).isEqualTo(StatusOrdemServico.ABERTA);
        assertThat(ordem.descricaoProblema()).isEqualTo("Não liga");
        assertThat(ordem.valorTotal()).isEqualTo(new BigDecimal("0.00"));
        assertThat(ordem.dataAbertura()).isEqualTo(relogio.instant());
        assertThat(ordem.itens()).isEmpty();
        assertThat(ordem.tecnicoId()).isNull();
        assertThat(ordem.diagnostico()).isNull();
        assertThat(ordem.dataConclusao()).isNull();
        verify(clientes).consultar(clienteId);
    }

    @Test
    void rejeitaEquipamentoSemCliente() {
        EquipamentoRepository repositorio = mock(EquipamentoRepository.class);
        when(clientes.consultar(clienteId)).thenThrow(new RecursoAusente("Cliente não encontrado."));
        var servico = new EquipamentoService(repositorio, clientes);

        assertThatThrownBy(() -> servico.cadastrar(new CadastroEquipamento("Tipo", "Marca", "Modelo", "S1", clienteId)))
                .isInstanceOf(RecursoAusente.class);
        verifyNoInteractions(repositorio);
    }

    @Test
    void rejeitaAberturaQuandoEquipamentoOuProprietarioNaoExiste() {
        when(equipamentos.consultar(equipamentoId)).thenThrow(new RecursoAusente("Equipamento não encontrado."));
        var dados = new SolicitacaoAssistencia(equipamentoId, "Não liga");
        assertThatThrownBy(() -> atendimento.abrir(dados)).isInstanceOf(RecursoAusente.class);

        doReturn(new EquipamentoDocument(equipamentoId, "Tipo", "Marca", "Modelo", "S1", clienteId))
                .when(equipamentos).consultar(equipamentoId);
        when(clientes.consultar(clienteId)).thenThrow(new RecursoAusente("Cliente não encontrado."));
        assertThatThrownBy(() -> atendimento.abrir(dados)).isInstanceOf(RecursoAusente.class);
        verifyNoInteractions(ordens);
    }

    private EquipamentoDocument equipamentoExistente() {
        var equipamento = new EquipamentoDocument(equipamentoId, "Tipo", "Marca", "Modelo", "S1", clienteId);
        when(equipamentos.consultar(equipamentoId)).thenReturn(equipamento);
        when(clientes.consultar(clienteId))
                .thenReturn(new br.ufg.sate.api.model.ClienteDocument(clienteId, "Cliente", "00000000000",
                        "0000", "cliente@example.test"));
        return equipamento;
    }
}
