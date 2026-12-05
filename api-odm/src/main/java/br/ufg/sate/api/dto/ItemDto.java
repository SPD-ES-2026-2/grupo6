package br.ufg.sate.api.dto;

import java.math.BigDecimal;

public record ItemDto(String id, String servicoId, int quantidade, BigDecimal valorUnitario,
                      BigDecimal subtotal) {}
