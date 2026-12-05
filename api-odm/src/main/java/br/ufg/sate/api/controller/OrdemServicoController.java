package br.ufg.sate.api.controller;

import br.ufg.sate.api.dto.*;
import br.ufg.sate.api.model.OrdemServicoDocument;
import br.ufg.sate.api.model.StatusOrdemServico;
import br.ufg.sate.api.service.OrdemServicoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import java.net.URI;
import br.ufg.sate.api.mapper.ApiMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** Abre solicitações e consulta o atendimento. O Desktop controla a evolução técnica. */
@RestController
@RequestMapping("/api/v1/ordens-servico")
@Tag(name = "Ordens de serviço")
public class OrdemServicoController {

    private final OrdemServicoService ordens;

    public OrdemServicoController(OrdemServicoService ordens) {
        this.ordens = ordens;
    }

    @Operation(summary = "Abre uma solicitação de assistência", description = "Gera o UUID e inicia a ordem como ABERTA, sem atribuição técnica ou orçamento.")
    @ApiResponse(responseCode = "201", description = "Recurso criado, com Location")
    @ApiResponse(responseCode = "400", description = "Entrada inválida", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Recurso ou referência inexistente", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "MongoDB indisponível", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<OrdemDto> abrir(@Valid @RequestBody SolicitacaoAssistencia dados) {
        OrdemDto ordem = ApiMapper.ordem(ordens.abrir(dados));
        return ResponseEntity.created(URI.create("/api/v1/ordens-servico/" + ordem.id())).body(ordem);
    }

    @Operation(summary = "Lista ordens de serviço", description = "Combina os filtros por cliente, equipamento, técnico e situação.")
    @GetMapping
    public List<OrdemDto> listar(@RequestParam(name = "clienteId", required = false) String clienteId,
                                @RequestParam(name = "equipamentoId", required = false) String equipamentoId,
                                @RequestParam(name = "tecnicoId", required = false) String tecnicoId,
                                @RequestParam(name = "status", required = false) StatusOrdemServico status) {
        return ordens.listar(clienteId, equipamentoId, tecnicoId, status).stream().map(ApiMapper::ordem).toList();
    }

    @Operation(summary = "Consulta ordem por UUID", description = "Inclui a composição persistida e o valor total.")
    @GetMapping("/{id}")
    public OrdemDto consultar(@PathVariable("id") String id) {
        return ApiMapper.ordem(ordens.consultar(id));
    }

    @Operation(summary = "Consulta a situação do atendimento")
    @GetMapping("/{id}/status")
    public SituacaoOrdemDto situacao(@PathVariable("id") String id) {
        OrdemServicoDocument ordem = ordens.consultar(id);
        return new SituacaoOrdemDto(ordem.id(), ordem.status());
    }

    @Operation(summary = "Consulta o diagnóstico persistido")
    @ApiResponse(responseCode = "200", description = "Informação encontrada")
    @ApiResponse(responseCode = "204", content = @Content, description = "Ordem ainda sem diagnóstico")
    @ApiResponse(responseCode = "404", description = "Ordem inexistente")
    @GetMapping("/{id}/diagnostico")
    public ResponseEntity<DiagnosticoDto> diagnostico(@PathVariable("id") String id) {
        var diagnostico = ordens.consultar(id).diagnostico();
        return diagnostico == null ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(ApiMapper.diagnostico(diagnostico));
    }

    @Operation(summary = "Consulta itens e preços unitários históricos")
    @GetMapping("/{id}/itens")
    public List<ItemDto> itens(@PathVariable("id") String id) {
        return ApiMapper.itens(ordens.consultar(id));
    }

    @Operation(summary = "Consulta os valores do orçamento persistido")
    @ApiResponse(responseCode = "200", description = "Informação encontrada")
    @ApiResponse(responseCode = "204", content = @Content, description = "Ordem ainda sem itens no orçamento")
    @ApiResponse(responseCode = "404", description = "Ordem inexistente")
    @GetMapping("/{id}/orcamento")
    public ResponseEntity<OrcamentoDto> orcamento(@PathVariable("id") String id) {
        OrdemServicoDocument ordem = ordens.consultar(id);
        if (ordem.itens().isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(new OrcamentoDto(ordem.id(), ordem.valorTotal(), ApiMapper.itens(ordem)));
    }
}
