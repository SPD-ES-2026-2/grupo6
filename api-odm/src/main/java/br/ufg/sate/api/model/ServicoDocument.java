package br.ufg.sate.api.model;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.FieldType;
import org.springframework.data.mongodb.core.mapping.MongoId;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;

/** Serviço do catálogo com preço vigente armazenado em Decimal128. */
@Document("servicos")
public record ServicoDocument(@MongoId(FieldType.STRING) String id, String nome, String descricao,
                              @Field(targetType = FieldType.DECIMAL128) BigDecimal valorBase) {

    public ServicoDocument {
        id = Valores.uuid(id);
        nome = Valores.texto(nome);
        descricao = Valores.texto(descricao);
        valorBase = Valores.dinheiro(valorBase);
    }
}
