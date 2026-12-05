package br.ufg.sate.api.dto;

import br.ufg.sate.api.model.StatusOrdemServico;

public record SituacaoOrdemDto(String ordemId, StatusOrdemServico status) {}
