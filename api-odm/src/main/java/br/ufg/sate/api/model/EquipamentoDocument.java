package br.ufg.sate.api.model;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.FieldType;
import org.springframework.data.mongodb.core.mapping.MongoId;
import org.springframework.data.mongodb.core.index.Indexed;

/** Equipamento associado a exatamente um cliente por UUID textual. */
@Document("equipamentos")
public record EquipamentoDocument(@MongoId(FieldType.STRING) String id, String tipo, String marca,
                                  String modelo,
                                  @Indexed(name = "equipamento_serie") String numeroSerie,
                                  @Indexed(name = "equipamento_cliente") String clienteId) {

    public EquipamentoDocument {
        id = Valores.uuid(id);
        tipo = Valores.texto(tipo);
        marca = Valores.texto(marca);
        modelo = Valores.texto(modelo);
        numeroSerie = Valores.texto(numeroSerie);
        clienteId = Valores.uuid(clienteId);
    }
}
