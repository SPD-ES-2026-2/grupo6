package br.ufg.sate.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SolicitacaoAssistencia(
        @NotBlank @Schema(example = "20000000-0000-4000-8000-000000000001") String equipamentoId,
        @NotBlank @Size(max = 4000) @Schema(example = "Aquecimento durante o uso") String descricaoProblema) {}
