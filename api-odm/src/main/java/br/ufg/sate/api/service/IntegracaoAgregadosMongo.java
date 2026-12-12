package br.ufg.sate.api.service;

import br.ufg.sate.api.model.*;
import br.ufg.sate.integrador.AdaptadorRedis;
import br.ufg.sate.integrador.Canonico;
import br.ufg.sate.integrador.Evento;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/** Persiste a criação e sua pendência na mesma operação documental. */
final class IntegracaoAgregadosMongo {
    private static final String ORIGEM = "_integracao.origem";
    private static final String REVISAO = "_integracao.revisao";
    private static final String EVENTO = "_integracao.evento";
    private static final String RESULTADO = "_integracao.resultado";
    private final MongoTemplate mongo;

    IntegracaoAgregadosMongo(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    synchronized <T> T cadastrar(Evento.Tipo tipo, T modelo) {
        if (modelo instanceof EquipamentoDocument e) {
            exigirAtivo(Evento.Tipo.CLIENTE, e.clienteId());
        } else if (modelo instanceof OrdemServicoDocument o) {
            exigirAtivo(Evento.Tipo.EQUIPAMENTO, o.equipamentoId());
        }
        var documento = serializar(modelo);
        documento.put("_integracao", metadadosApi());
        mongo.insert(documento, colecao(tipo));
        return modelo;
    }

    private static Document metadadosApi() {
        return new Document("origem", "API").append("revisao", 1L)
                .append("evento", UUID.randomUUID().toString())
                .append("instante", java.util.Date.from(Instant.now().truncatedTo(ChronoUnit.MILLIS)));
    }

    void pendentes(List<Evento> eventos) {
        for (var tipo : List.of(Evento.Tipo.EQUIPAMENTO, Evento.Tipo.ORDEM)) {
            for (var documento : documentos(tipo).find(Filters.exists("_integracao", false)).limit(100)) {
                if (tipo == Evento.Tipo.ORDEM && !"ABERTA".equals(documento.getString("status"))) continue;
                documentos(tipo).updateOne(Filters.and(Filters.eq("_id", documento.getString("_id")),
                        Filters.exists("_integracao", false)), Updates.set("_integracao", metadadosApi()));
            }
            for (var documento : documentos(tipo).find(Filters.and(Filters.eq(ORIGEM, "API"),
                    Filters.exists(EVENTO), Filters.exists(RESULTADO, false))).limit(100)) {
                var meta = documento.get("_integracao", Document.class);
                UUID id = UUID.fromString(documento.getString("_id"));
                Canonico.Entidade entidade = tipo == Evento.Tipo.EQUIPAMENTO
                        ? new Canonico.Equipamento(id, documento.getString("tipo"), documento.getString("marca"),
                        documento.getString("modelo"), documento.getString("numeroSerie"),
                        UUID.fromString(documento.getString("clienteId")))
                        : new Canonico.Ordem(id, UUID.fromString(documento.getString("equipamentoId")), null,
                        documento.getDate("dataAbertura").toInstant(), null, documento.getString("descricaoProblema"),
                        Canonico.Estado.ABERTA, java.math.BigDecimal.ZERO, null, List.of());
                var evento = AdaptadorRedis.evento(UUID.fromString(meta.getString("evento")), Evento.Origem.API,
                        1, tipo, Evento.Operacao.CREATE, id, entidade);
                eventos.add(new Evento(evento.eventId(), id, tipo, evento.operation(), evento.source(),
                        meta.getDate("instante").toInstant(), 1, 1, null, evento.payload()));
            }
        }
    }

    void confirmar(AdaptadorRedis.Confirmacao ack) {
        for (var tipo : List.of(Evento.Tipo.EQUIPAMENTO, Evento.Tipo.ORDEM)) {
            documentos(tipo).updateOne(Filters.and(Filters.eq(ORIGEM, "API"),
                    Filters.eq(EVENTO, ack.eventId().toString()), Filters.exists(RESULTADO, false)),
                    Updates.set(RESULTADO, ack.resultado().name()));
        }
    }

    synchronized void aplicar(Evento evento, Canonico.Entidade dados) throws Exception {
        var tipo = evento.entityType();
        var documentos = documentos(tipo);
        String id = evento.entityId().toString();
        var atual = documentos.find(Filters.eq("_id", id)).first();
        var meta = atual == null ? null : atual.get("_integracao", Document.class);
        boolean ordemApi = tipo == Evento.Tipo.ORDEM && meta != null && "API".equals(meta.getString("origem"));
        if (atual != null && !ordemApi && (meta == null || !"DESKTOP".equals(meta.getString("origem")))) {
            throw new AdaptadorRedis.Conflito();
        }
        if (meta != null && !ordemApi && meta.getLong("revisao") >= evento.revision()) return;
        if (dados == null) {
            excluir(evento, atual);
            return;
        }
        if (excluido(tipo, id)) return;

        Object modelo = switch (dados) {
            case Canonico.Equipamento e -> {
                exigir(Evento.Tipo.CLIENTE, e.clienteId());
                if (atual != null && !atual.getString("clienteId").equals(e.clienteId().toString())
                        && documentos(Evento.Tipo.ORDEM).find(Filters.eq("equipamentoId", id)).first() != null) {
                    throw new AdaptadorRedis.Conflito();
                }
                yield new EquipamentoDocument(id, e.tipo(), e.marca(), e.modelo(), e.numeroSerie(),
                        e.clienteId().toString());
            }
            case Canonico.Tecnico t -> new TecnicoDocument(id, t.nome(), t.especialidade(), t.telefone(), t.email());
            case Canonico.Servico s -> new ServicoDocument(id, s.nome(), s.descricao(), s.valorBase());
            case Canonico.Ordem o -> {
                exigir(Evento.Tipo.EQUIPAMENTO, o.equipamentoId());
                if (o.tecnicoId() != null) exigir(Evento.Tipo.TECNICO, o.tecnicoId());
                for (var item : o.itens()) exigir(Evento.Tipo.SERVICO, item.servicoId());
                if (ordemApi && (!atual.getString("equipamentoId").equals(o.equipamentoId().toString())
                        || !atual.getDate("dataAbertura").toInstant().equals(o.dataAbertura())
                        || !atual.getString("descricaoProblema").equals(o.descricaoProblema()))) {
                    throw new AdaptadorRedis.Conflito();
                }
                yield ordem(o);
            }
            case Canonico.Cliente c -> throw new IllegalArgumentException("Cliente usa o adaptador de cadastro.");
        };

        var substituto = serializar(modelo).append("_integracao",
                new Document("origem", "DESKTOP").append("revisao", evento.revision())
                        .append("evento", evento.eventId().toString()));
        if (atual == null) {
            try {
                mongo.insert(substituto, colecao(tipo));
            } catch (DuplicateKeyException ex) {
                throw new IllegalStateException("Inserção concorrente. Reenvio necessário.");
            }
        } else {
            var alteracao = documentos.replaceOne(Filters.and(Filters.eq("_id", id),
                    Filters.eq(ORIGEM, meta.getString("origem")), Filters.eq(REVISAO, meta.getLong("revisao"))),
                    substituto);
            if (alteracao.getMatchedCount() == 0) throw new IllegalStateException("Revisão concorrente.");
        }
    }

    synchronized void excluir(Evento evento, Document atual) throws AdaptadorRedis.Conflito {
        var tipo = evento.entityType();
        String id = evento.entityId().toString();
        var tombstones = mongo.getCollection("integracao_tombstones");
        String chave = tipo + ":" + id;
        if (tipo == Evento.Tipo.ORDEM) throw new AdaptadorRedis.Conflito();
        if (atual != null) {
            var meta = atual.get("_integracao", Document.class);
            if (meta == null || !"DESKTOP".equals(meta.getString("origem"))) throw new AdaptadorRedis.Conflito();
            if (meta.getLong("revisao") >= evento.revision()) return;
        }
        var vinculado = switch (tipo) {
            case CLIENTE -> documentos(Evento.Tipo.EQUIPAMENTO).find(Filters.eq("clienteId", id)).first();
            case EQUIPAMENTO -> documentos(Evento.Tipo.ORDEM).find(Filters.eq("equipamentoId", id)).first();
            case TECNICO -> documentos(Evento.Tipo.ORDEM).find(Filters.eq("tecnicoId", id)).first();
            case SERVICO -> documentos(Evento.Tipo.ORDEM).find(Filters.eq("itens.servicoId", id)).first();
            case ORDEM -> throw new IllegalArgumentException("Ordem não pode ser excluída.");
        };
        if (vinculado != null) throw new AdaptadorRedis.Conflito();
        tombstones.updateOne(Filters.eq("_id", chave),
                Updates.setOnInsert("revisao", evento.revision()), new com.mongodb.client.model.UpdateOptions().upsert(true));
        documentos(tipo).deleteOne(Filters.and(Filters.eq("_id", id), Filters.eq(ORIGEM, "DESKTOP"),
                Filters.lt(REVISAO, evento.revision())));
    }

    boolean excluido(Evento.Tipo tipo, String id) {
        return mongo.getCollection("integracao_tombstones").find(Filters.eq("_id", tipo + ":" + id)).first() != null;
    }

    private void exigirAtivo(Evento.Tipo tipo, String id) {
        if (excluido(tipo, id) || documentos(tipo).find(Filters.eq("_id", id)).first() == null) {
            throw new br.ufg.sate.api.exception.RecursoAusente("Referência indisponível.");
        }
    }

    private void exigir(Evento.Tipo tipo, UUID id) {
        if (excluido(tipo, id.toString()) || documentos(tipo).find(Filters.eq("_id", id.toString())).first() == null) {
            throw new IllegalStateException("Referência ainda não disponível.");
        }
    }

    private static OrdemServicoDocument ordem(Canonico.Ordem o) {
        var d = o.diagnostico();
        var diagnostico = d == null ? null : new DiagnosticoEmbedded(d.id().toString(), d.descricao(), d.dataDiagnostico());
        var itens = o.itens().stream().map(i -> new ItemOrdemServicoEmbedded(i.id().toString(),
                i.servicoId().toString(), i.quantidade(), i.valorUnitario())).toList();
        return new OrdemServicoDocument(o.id().toString(), o.equipamentoId().toString(),
                o.tecnicoId() == null ? null : o.tecnicoId().toString(), o.dataAbertura(), o.dataConclusao(),
                o.descricaoProblema(), StatusOrdemServico.valueOf(o.status().name()), o.valorTotal(), diagnostico, itens);
    }

    private Document serializar(Object modelo) {
        var bson = new Document();
        mongo.getConverter().write(modelo, bson);
        return bson;
    }

    private MongoCollection<Document> documentos(Evento.Tipo tipo) {
        return mongo.getCollection(colecao(tipo));
    }

    private static String colecao(Evento.Tipo tipo) {
        return switch (tipo) {
            case CLIENTE -> "clientes";
            case EQUIPAMENTO -> "equipamentos";
            case TECNICO -> "tecnicos";
            case SERVICO -> "servicos";
            case ORDEM -> "ordens_servico";
        };
    }
}
