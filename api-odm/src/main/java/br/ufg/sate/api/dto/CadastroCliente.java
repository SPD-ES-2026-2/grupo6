package br.ufg.sate.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;

@Schema(description = "Dados informados no cadastro de um cliente")
public record CadastroCliente(
        @NotBlank @Schema(example = "Cliente Exemplo") String nome,
        @NotBlank @Schema(example = "000.000.000-00") String cpf,
        @NotBlank @Schema(example = "+55 00 00000-0000") String telefone,
        @NotBlank @Email @Schema(example = "cliente@example.test") String email) {}
