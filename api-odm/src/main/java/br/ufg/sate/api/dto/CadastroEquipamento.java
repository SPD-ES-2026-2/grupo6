package br.ufg.sate.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record CadastroEquipamento(
        @NotBlank @Schema(example = "Notebook") String tipo,
        @NotBlank @Schema(example = "Marca Fictícia") String marca,
        @NotBlank @Schema(example = "Modelo A") String modelo,
        @NotBlank @Schema(example = "DEMO-001") String numeroSerie,
        @NotBlank @Schema(example = "10000000-0000-4000-8000-000000000001") String clienteId) {}
