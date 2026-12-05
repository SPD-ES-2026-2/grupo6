package br.ufg.sate.api.controller;

import br.ufg.sate.api.dto.ServicoDto;
import br.ufg.sate.api.service.CatalogoService;
import br.ufg.sate.api.mapper.ApiMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/servicos")
@Tag(name = "Serviços")
public class ServicoController {

    private final CatalogoService catalogo;

    public ServicoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @Operation(summary = "Lista serviços", description = "Consulta ao cadastro mantido sob autoridade do Desktop.")
    @GetMapping
    public List<ServicoDto> listar(@RequestParam(name = "nome", required = false) String nome) {
        return catalogo.servicos(nome).stream().map(ApiMapper::servico).toList();
    }

    @Operation(summary = "Consulta serviço por UUID")
    @GetMapping("/{id}")
    public ServicoDto consultar(@PathVariable("id") String id) {
        return ApiMapper.servico(catalogo.servico(id));
    }
}
