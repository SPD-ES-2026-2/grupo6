package br.ufg.sate.api.controller;

import br.ufg.sate.api.dto.TecnicoDto;
import br.ufg.sate.api.service.CatalogoService;
import br.ufg.sate.api.mapper.ApiMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tecnicos")
@Tag(name = "Técnicos")
public class TecnicoController {

    private final CatalogoService catalogo;

    public TecnicoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @Operation(summary = "Lista técnicos", description = "Consulta ao cadastro mantido sob autoridade do Desktop.")
    @GetMapping
    public List<TecnicoDto> listar(@RequestParam(name = "nome", required = false) String nome, @RequestParam(name = "especialidade", required = false) String especialidade) {
        return catalogo.tecnicos(nome, especialidade).stream().map(ApiMapper::tecnico).toList();
    }

    @Operation(summary = "Consulta técnico por UUID")
    @GetMapping("/{id}")
    public TecnicoDto consultar(@PathVariable("id") String id) {
        return ApiMapper.tecnico(catalogo.tecnico(id));
    }
}
