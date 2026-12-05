package br.ufg.sate.api.controller;

import br.ufg.sate.api.dto.CadastroEquipamento;
import br.ufg.sate.api.dto.EquipamentoDto;
import br.ufg.sate.api.dto.OrdemDto;
import br.ufg.sate.api.service.EquipamentoService;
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

/** Expõe cadastro, consulta e histórico do equipamento vinculado ao proprietário. */
@RestController
@RequestMapping("/api/v1/equipamentos")
@Tag(name = "Equipamentos")
public class EquipamentoController {

    private final EquipamentoService equipamentos;
    private final OrdemServicoService ordens;

    public EquipamentoController(EquipamentoService equipamentos, OrdemServicoService ordens) {
        this.equipamentos = equipamentos;
        this.ordens = ordens;
    }

    @Operation(summary = "Lista equipamentos", description = "Filtros por UUID do cliente e número de série exato.")
    @GetMapping
    public List<EquipamentoDto> listar(@RequestParam(name = "clienteId", required = false) String clienteId,
                                      @RequestParam(name = "numeroSerie", required = false) String numeroSerie) {
        return equipamentos.listar(clienteId, numeroSerie).stream().map(ApiMapper::equipamento).toList();
    }

    @Operation(summary = "Consulta equipamento por UUID")
    @GetMapping("/{id}")
    public EquipamentoDto consultar(@PathVariable("id") String id) {
        return ApiMapper.equipamento(equipamentos.consultar(id));
    }

    @Operation(summary = "Consulta histórico de manutenção", description = "Ordens mais recentes primeiro, incluindo solicitações abertas.")
    @GetMapping("/{id}/historico")
    public List<OrdemDto> historico(@PathVariable("id") String id) {
        return ordens.historico(id).stream().map(ApiMapper::ordem).toList();
    }

    @Operation(summary = "Cadastra um equipamento vinculado a um cliente existente")
    @ApiResponse(responseCode = "201", description = "Recurso criado, com Location")
    @ApiResponse(responseCode = "400", description = "Entrada inválida", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Recurso ou referência inexistente", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "MongoDB indisponível", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<EquipamentoDto> cadastrar(@Valid @RequestBody CadastroEquipamento dados) {
        EquipamentoDto equipamento = ApiMapper.equipamento(equipamentos.cadastrar(dados));
        return ResponseEntity.created(URI.create("/api/v1/equipamentos/" + equipamento.id())).body(equipamento);
    }
}
