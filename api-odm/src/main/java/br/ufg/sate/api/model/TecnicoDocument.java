package br.ufg.sate.api.model;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.FieldType;
import org.springframework.data.mongodb.core.mapping.MongoId;

/** Técnico registrado no cadastro de responsabilidade do Desktop. */
@Document("tecnicos")
public record TecnicoDocument(@MongoId(FieldType.STRING) String id, String nome, String especialidade,
                              String telefone, String email) {

    public TecnicoDocument {
        id = Valores.uuid(id);
        nome = Valores.texto(nome);
        especialidade = Valores.texto(especialidade);
        telefone = Valores.texto(telefone);
        email = Valores.texto(email);
    }
}
