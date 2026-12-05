package br.ufg.sate.api.model;

import br.ufg.sate.api.exception.DadosInvalidos;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.FieldType;
import org.springframework.data.mongodb.core.mapping.MongoId;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;

/** Atendimento com diagnóstico e itens pertencentes ao mesmo documento. */
@Document("ordens_servico")
@CompoundIndex(name = "ordem_equipamento_abertura", def = "{'equipamentoId': 1, 'dataAbertura': -1}")
@CompoundIndex(name = "ordem_tecnico_abertura", def = "{'tecnicoId': 1, 'dataAbertura': -1}")
@CompoundIndex(name = "ordem_status_abertura", def = "{'status': 1, 'dataAbertura': -1}")
@CompoundIndex(name = "ordem_item_servico", def = "{'itens.servicoId': 1}")
public record OrdemServicoDocument(@MongoId(FieldType.STRING) String id, String equipamentoId, String tecnicoId,
                                   Instant dataAbertura, Instant dataConclusao, String descricaoProblema,
                                   StatusOrdemServico status,
                                   @Field(targetType = FieldType.DECIMAL128) BigDecimal valorTotal,
                                   DiagnosticoEmbedded diagnostico, List<ItemOrdemServicoEmbedded> itens) {

    public OrdemServicoDocument {
        id = Valores.uuid(id);
        equipamentoId = Valores.uuid(equipamentoId);
        tecnicoId = tecnicoId == null ? null : Valores.uuid(tecnicoId);
        dataAbertura = Valores.instante(dataAbertura);
        dataConclusao = dataConclusao == null ? null : Valores.instante(dataConclusao);
        if (dataConclusao != null && dataConclusao.isBefore(dataAbertura)) {
            throw new DadosInvalidos("A conclusão deve ser igual ou posterior à abertura.");
        }
        descricaoProblema = Valores.texto(descricaoProblema);
        if (status == null) {
            throw new DadosInvalidos("Informe a situação da ordem.");
        }
        itens = itens == null ? List.of() : List.copyOf(itens);
        var ids = new HashSet<String>();
        BigDecimal soma = BigDecimal.ZERO;
        for (ItemOrdemServicoEmbedded item : itens) {
            if (!ids.add(item.id())) {
                throw new DadosInvalidos("A ordem possui um identificador de item repetido.");
            }
            soma = soma.add(item.subtotal());
        }
        valorTotal = Valores.dinheiro(valorTotal);
        if (valorTotal.compareTo(soma) != 0) {
            throw new DadosInvalidos("O total deve corresponder à soma dos itens históricos.");
        }
    }
}
