package br.ufg.sate.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cliente cadastrado no SATE")
public record ClienteDto(String id, String nome, String cpf, String telefone, String email) {}
