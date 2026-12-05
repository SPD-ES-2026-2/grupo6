package br.ufg.sate.api.controller;

import br.ufg.sate.api.dto.CadastroCliente;
import br.ufg.sate.api.dto.ClienteDto;
import br.ufg.sate.api.service.ClienteService;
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

/** Expõe cadastro e consulta de clientes. A unicidade do CPF é verificada na persistência. */
@RestController
@RequestMapping("/api/v1/clientes")
@Tag(name = "Clientes")
public class ClienteController {

    private final ClienteService clientes;

    public ClienteController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @Operation(summary = "Lista clientes", description = "Filtros por CPF normalizado e trecho do nome.")
    @GetMapping
    public List<ClienteDto> listar(@RequestParam(name = "cpf", required = false) String cpf,
                                  @RequestParam(name = "nome", required = false) String nome) {
        return clientes.listar(cpf, nome).stream().map(ApiMapper::cliente).toList();
    }

    @Operation(summary = "Consulta cliente por UUID")
    @GetMapping("/{id}")
    public ClienteDto consultar(@PathVariable("id") String id) {
        return ApiMapper.cliente(clientes.consultar(id));
    }

    @Operation(summary = "Cadastra um cliente")
    @ApiResponse(responseCode = "201", description = "Recurso criado, com Location")
    @ApiResponse(responseCode = "400", description = "Entrada inválida", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Conflito de unicidade", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "MongoDB indisponível", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<ClienteDto> cadastrar(@Valid @RequestBody CadastroCliente dados) {
        ClienteDto cliente = ApiMapper.cliente(clientes.cadastrar(dados));
        return ResponseEntity.created(URI.create("/api/v1/clientes/" + cliente.id())).body(cliente);
    }
}
