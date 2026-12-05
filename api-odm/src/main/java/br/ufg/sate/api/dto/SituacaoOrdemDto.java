package br.ufg.sate.api.dto;

import br.ufg.sate.api.model.StatusOrdemServico;

/** Estado registrado para uma ordem identificada por UUID. */
public record SituacaoOrdemDto(String ordemId, StatusOrdemServico status) {}
