package br.ufg.sate.api.controller;

import br.ufg.sate.api.dto.CadastroCliente;
import br.ufg.sate.api.exception.DadosInvalidos;
import br.ufg.sate.api.exception.RecursoAusente;
import br.ufg.sate.api.model.ClienteDocument;
import br.ufg.sate.api.model.OrdemServicoDocument;
import br.ufg.sate.api.model.StatusOrdemServico;
import br.ufg.sate.api.service.ClienteService;
import br.ufg.sate.api.service.EquipamentoService;
import br.ufg.sate.api.service.OrdemServicoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ClienteController.class, EquipamentoController.class, OrdemServicoController.class})
@ActiveProfiles("test")
class ContratosRestTest {

    private static final String ID = "10000000-0000-4000-8000-000000000001";
    private static final String CLIENTES = "/api/v1/clientes";
    private static final String ORDENS = "/api/v1/ordens-servico";
    private static final String CLIENTE_JSON = """
            {"nome":"Cliente Teste","cpf":"001.234.567-89","telefone":"0000","email":"cliente@example.test"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClienteService clientes;
    @MockitoBean
    private EquipamentoService equipamentos;
    @MockitoBean
    private OrdemServicoService ordens;

    @Test
    void cadastro201VinculaLocationEConsultaRetornaJson() throws Exception {
        var cliente = new ClienteDocument(ID, "Cliente Teste", "00123456789", "0000", "cliente@example.test");
        when(clientes.cadastrar(any(CadastroCliente.class))).thenReturn(cliente);
        when(clientes.consultar(ID)).thenReturn(cliente);

        mvc.perform(post(CLIENTES).contentType(MediaType.APPLICATION_JSON).content(CLIENTE_JSON))
                .andExpect(status().isCreated()).andExpect(header().string("Location", CLIENTES + "/" + ID))
                .andExpect(jsonPath("$.cpf").value("00123456789"));
        mvc.perform(get(CLIENTES + "/" + ID)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(ID));
    }

    @Test
    void validaDtoERejeitaJsonInvalido() throws Exception {
        mvc.perform(post(CLIENTES).contentType(MediaType.APPLICATION_JSON).content(
                        CLIENTE_JSON.replace("cliente@example.test", "invalido")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos[0]").value("email"));
        mvc.perform(post(CLIENTES).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        verifyNoInteractions(clientes);
    }

    @Test
    void diferenciaUuidInvalidoDeRecursoAusente() throws Exception {
        when(clientes.consultar("invalido")).thenThrow(new DadosInvalidos("Informe um UUID no formato canônico."));
        when(clientes.consultar(ID)).thenThrow(new RecursoAusente("Cliente não encontrado."));
        mvc.perform(get(CLIENTES + "/invalido")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mvc.perform(get(CLIENTES + "/" + ID)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void converteDuplicidadeEm409SemExporCausa() throws Exception {
        when(clientes.cadastrar(any())).thenThrow(new DuplicateKeyException("CPF privado"));
        mvc.perform(post(CLIENTES).contentType(MediaType.APPLICATION_JSON).content(CLIENTE_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O cadastro viola uma restrição de unicidade."));
    }

    @Test
    void indisponibilidadeRetorna503EPreservaSigilo() throws Exception {
        when(clientes.listar(null, null)).thenThrow(new DataAccessResourceFailureException("uri privada"));
        mvc.perform(get(CLIENTES)).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("MongoDB indisponível. Tente novamente."))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void recusaEscritaDeEstadoItensOuTecnicoEExclusaoFisica() throws Exception {
        for (String campo : List.of("status", "valorTotal", "tecnicoId", "diagnostico", "itens", "dataConclusao")) {
            String dados = """
                    {"equipamentoId":"%s","descricaoProblema":"Teste","%s":"indevido"}
                    """.formatted(ID, campo);
            mvc.perform(post(ORDENS).contentType(MediaType.APPLICATION_JSON).content(dados))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(delete(CLIENTES + "/" + ID)).andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/api/v1/equipamentos/" + ID)).andExpect(status().isMethodNotAllowed());
        mvc.perform(put(ORDENS + "/" + ID)).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(ordens, clientes, equipamentos);
    }

    @Test
    void diagnosticoEOrcamentoAusentesSao204EOrdemAusenteE404() throws Exception {
        var ordem = new OrdemServicoDocument(ID, ID, null, Instant.parse("2026-07-16T12:00:00Z"),
                null, "Teste", StatusOrdemServico.ABERTA, BigDecimal.ZERO, null, List.of());
        when(ordens.consultar(ID)).thenReturn(ordem);
        mvc.perform(get(ORDENS + "/" + ID + "/diagnostico")).andExpect(status().isNoContent());
        mvc.perform(get(ORDENS + "/" + ID + "/orcamento")).andExpect(status().isNoContent());
        mvc.perform(get(ORDENS + "/" + ID + "/itens")).andExpect(status().isOk())
                .andExpect(content().json("[]"));

        when(ordens.consultar(ID)).thenThrow(new RecursoAusente("Ordem de serviço não encontrada."));
        mvc.perform(get(ORDENS + "/" + ID + "/diagnostico")).andExpect(status().isNotFound());
        mvc.perform(get(ORDENS + "/" + ID + "/orcamento")).andExpect(status().isNotFound());
    }
}
