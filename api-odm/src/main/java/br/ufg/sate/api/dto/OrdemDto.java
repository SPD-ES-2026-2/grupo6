package br.ufg.sate.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import br.ufg.sate.api.model.StatusOrdemServico;

/** Representação pública da ordem, com total e itens persistidos. */
public record OrdemDto(String id, String equipamentoId, String tecnicoId, Instant dataAbertura,
                       Instant dataConclusao, String descricaoProblema, StatusOrdemServico status,
                       BigDecimal valorTotal, DiagnosticoDto diagnostico, List<ItemDto> itens) {}
