package br.ufg.sate.api.service;

import br.ufg.sate.api.model.ClienteDocument;
import br.ufg.sate.integrador.AdaptadorRedis;
import br.ufg.sate.integrador.Canais;
import br.ufg.sate.integrador.Canonico;
import br.ufg.sate.integrador.Evento;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import jakarta.annotation.PreDestroy;
import org.bson.Document;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.env.Environment;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A criação da API e sua pendência ocupam o mesmo documento MongoDB. */
@Component
@ConditionalOnExpression("'${SATE_REDIS_URI:}' != ''")
class IntegracaoClientesMongo implements AdaptadorRedis.Persistencia {

    private static final String ORIGEM = "_integracao.origem";
    private static final String REVISAO = "_integracao.revisao";
    private static final String EVENTO = "_integracao.evento";
    private static final String RESULTADO = "_integracao.resultado";
    private final MongoTemplate mongo;
    private final IntegracaoAgregadosMongo agregados;
    private final AdaptadorRedis adaptador;

    IntegracaoClientesMongo(MongoTemplate mongo, Environment ambiente) {
        this.mongo = mongo;
        agregados = new IntegracaoAgregadosMongo(mongo);
        if (ambiente.getProperty("SATE_RECONCILIAR", Boolean.class, false)) {
            for (String colecao : List.of("clientes", "equipamentos", "ordens_servico")) {
                var documentos = mongo.getCollection(colecao);
                for (Document anterior : documentos.find(Filters.and(Filters.eq(ORIGEM, "API"),
                        Filters.in(RESULTADO, "APLICADO", "ESGOTADO")))) {
                    documentos.updateOne(Filters.and(Filters.eq("_id", anterior.getString("_id")),
                            Filters.eq(ORIGEM, "API"), Filters.in(RESULTADO, "APLICADO", "ESGOTADO")),
                            Updates.combine(Updates.set(EVENTO, UUID.randomUUID().toString()), Updates.unset(RESULTADO)));
                }
            }
        }
        adaptador = new AdaptadorRedis(ambiente.getRequiredProperty("SATE_REDIS_URI"),
                new Canais(ambiente.getProperty("SATE_REDIS_PREFIX", "sate")), Evento.Origem.API, this);
    }

    ClienteDocument cadastrar(ClienteDocument cliente) {
        mongo.insert(bson(cliente).append("_integracao", metadadosOrigem()), "clientes");
        return cliente;
    }

    private static Document metadadosOrigem() {
        return new Document("origem", "API").append("revisao", 1L)
                .append("evento", UUID.randomUUID().toString())
                .append("instante", java.util.Date.from(Instant.now().truncatedTo(ChronoUnit.MILLIS)));

    }

    <T> T cadastrar(Evento.Tipo tipo, T modelo) {
        return agregados.cadastrar(tipo, modelo);
    }

    private MongoCollection<Document> clientes() {
        return mongo.getCollection("clientes");
    }

    @Override
    public List<Evento> pendentes() {
        for (Document cliente : clientes().find(Filters.exists("_integracao", false)).limit(100)) {
            clientes().updateOne(Filters.and(Filters.eq("_id", cliente.getString("_id")),
                    Filters.exists("_integracao", false)), Updates.set("_integracao", metadadosOrigem()));
        }
        var eventos = new ArrayList<Evento>();
        for (Document cliente : clientes().find(Filters.and(Filters.eq(ORIGEM, "API"),
                Filters.exists(EVENTO), Filters.exists(RESULTADO, false))).limit(100)) {
            Document dados = cliente.get("_integracao", Document.class);
            UUID id = UUID.fromString(cliente.getString("_id"));
            var evento = AdaptadorRedis.cliente(UUID.fromString(dados.getString("evento")), Evento.Origem.API,
                    1, Evento.Operacao.CREATE, id, new Canonico.Cliente(id, cliente.getString("nome"),
                    cliente.getString("cpf"), cliente.getString("telefone"), cliente.getString("email")));
            eventos.add(new Evento(evento.eventId(), id, evento.entityType(), evento.operation(), evento.source(),
                    dados.getDate("instante").toInstant(), 1, 1, null, evento.payload()));
        }
        agregados.pendentes(eventos);
        return eventos;
    }

    @Override
    public void confirmar(AdaptadorRedis.Confirmacao ack) {
        agregados.confirmar(ack);
        clientes().updateOne(Filters.and(Filters.eq(ORIGEM, "API"), Filters.eq(EVENTO, ack.eventId().toString()),
                Filters.exists(RESULTADO, false)), Updates.set(RESULTADO, ack.resultado().name()));
    }

    @Override
    public void aplicar(Evento evento, Canonico.Entidade entidade) throws Exception {
        if (evento.entityType() != Evento.Tipo.CLIENTE) {
            agregados.aplicar(evento, entidade);
            return;
        }
        var dados = (Canonico.Cliente) entidade;
        String id = evento.entityId().toString();
        Document atual = clientes().find(Filters.eq("_id", id)).first();
        if (atual != null) {
            Document meta = atual.get("_integracao", Document.class);
            if (meta == null || !"DESKTOP".equals(meta.getString("origem"))) throw new AdaptadorRedis.Conflito();
            if (meta.getLong("revisao") >= evento.revision()) return;
        }
        if (dados == null) {
            agregados.excluir(evento, atual);
            return;
        }
        if (agregados.excluido(Evento.Tipo.CLIENTE, id)) return;

        var cliente = new ClienteDocument(id, dados.nome(), dados.cpf(), dados.telefone(), dados.email());
        var substituto = bson(cliente).append("_integracao",
                new Document("origem", "DESKTOP").append("revisao", evento.revision())
                        .append("evento", evento.eventId().toString()));
        try {
            if (atual == null) {
                mongo.insert(substituto, "clientes");
            } else {
                var resultado = clientes().replaceOne(Filters.and(Filters.eq("_id", id), Filters.eq(ORIGEM, "DESKTOP"),
                        Filters.lt(REVISAO, evento.revision())), substituto);
                if (resultado.getMatchedCount() == 0) {
                    var concorrente = clientes().find(Filters.and(Filters.eq("_id", id),
                            Filters.eq(ORIGEM, "DESKTOP"), Filters.gte(REVISAO, evento.revision()))).first();
                    if (concorrente == null) throw new AdaptadorRedis.Conflito();
                }
            }
        } catch (DuplicateKeyException | com.mongodb.MongoWriteException ex) {
            if (ex instanceof com.mongodb.MongoWriteException escrita && escrita.getError().getCode() != 11000) throw ex;
            var concorrente = clientes().find(Filters.and(Filters.eq("_id", id),
                    Filters.eq(ORIGEM, "DESKTOP"), Filters.gte(REVISAO, evento.revision()))).first();
            if (concorrente == null) throw new AdaptadorRedis.Conflito();
        }
    }

    private static Document bson(ClienteDocument cliente) {
        return new Document("_id", cliente.id()).append("nome", cliente.nome()).append("cpf", cliente.cpf())
                .append("telefone", cliente.telefone()).append("email", cliente.email());
    }

    @PreDestroy
    void encerrar() {
        adaptador.close();
    }
}
