package br.ufg.sate.api.model;

import br.ufg.sate.api.exception.DadosInvalidos;

import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;
import java.math.BigDecimal;

/** Item com referência textual ao catálogo e preço unitário histórico. */
public record ItemOrdemServicoEmbedded(@Field("id") String id, String servicoId, int quantidade,
                                       @Field(targetType = FieldType.DECIMAL128) BigDecimal valorUnitario) {

    public ItemOrdemServicoEmbedded {
        id = Valores.uuid(id);
        servicoId = Valores.uuid(servicoId);
        if (quantidade <= 0) {
            throw new DadosInvalidos("A quantidade deve ser maior que zero.");
        }
        valorUnitario = Valores.dinheiro(valorUnitario);
    }

    public BigDecimal subtotal() {
        return valorUnitario.multiply(BigDecimal.valueOf(quantidade));
    }
}
