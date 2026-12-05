package br.ufg.sate.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Composição e valores históricos do orçamento")
public record OrcamentoDto(String ordemId, BigDecimal valorTotal, List<ItemDto> itens) {}
