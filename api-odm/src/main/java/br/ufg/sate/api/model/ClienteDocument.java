package br.ufg.sate.api.model;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.FieldType;
import org.springframework.data.mongodb.core.mapping.MongoId;
import org.springframework.data.mongodb.core.index.Indexed;

/** Cadastro do cliente com CPF normalizado e único. */
@Document("clientes")
public record ClienteDocument(@MongoId(FieldType.STRING) String id, String nome,
                              @Indexed(name = "cpf_unico", unique = true) String cpf,
                              String telefone, String email) {

    public ClienteDocument {
        id = Valores.uuid(id);
        nome = Valores.texto(nome);
        cpf = Valores.cpf(cpf);
        telefone = Valores.texto(telefone);
        email = Valores.texto(email);
    }
}
