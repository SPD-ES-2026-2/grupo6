package br.ufg.sate.api.model;

import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;

/** Diagnóstico opcional que pertence à ordem que o incorpora. */
public record DiagnosticoEmbedded(@Field("id") String id, String descricao, Instant dataDiagnostico) {

    public DiagnosticoEmbedded {
        id = Valores.uuid(id);
        descricao = Valores.texto(descricao);
        dataDiagnostico = Valores.instante(dataDiagnostico);
    }
}
