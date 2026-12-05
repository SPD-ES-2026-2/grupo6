package br.ufg.sate.api.dto;

import java.math.BigDecimal;

public record ServicoDto(String id, String nome, String descricao, BigDecimal valorBase) {}
