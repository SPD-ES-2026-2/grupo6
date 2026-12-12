package br.ufg.sate.desktop.persistence;

import br.ufg.sate.desktop.dao.*;
import br.ufg.sate.desktop.model.Equipamento;
import br.ufg.sate.desktop.service.OrdemServicoService;
import br.ufg.sate.integrador.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Registro transacional de revisões e leitura de snapshots dos agregados Desktop. */
final class IntegracaoCadastrosSqlite implements AdaptadorRedis.Persistencia {
    private record OrigemTabela(String tabela, Evento.Tipo tipo) {}
    private static final List<OrigemTabela> TABELAS = List.of(
            new OrigemTabela("tecnico", Evento.Tipo.TECNICO), new OrigemTabela("servico", Evento.Tipo.SERVICO),
            new OrigemTabela("equipamento", Evento.Tipo.EQUIPAMENTO), new OrigemTabela("ordem_servico", Evento.Tipo.ORDEM));
    private final DatabaseManager banco;
    private final Connection sql;
    private final IntegracaoClientesSqlite clientes;
    private final ClienteDao proprietarios;
    private final EquipamentoDao equipamentos;
    private final TecnicoDao tecnicos;
    private final ServicoDao servicos;
    private final OrdemServicoService ordens;

    IntegracaoCadastrosSqlite(DatabaseManager banco, Connection sql) throws SQLException {
        this.banco = banco;
        this.sql = sql;
        clientes = new IntegracaoClientesSqlite(banco, sql);
        var fonte = banco.connectionSource();
        proprietarios = new ClienteDao(fonte);
        equipamentos = new EquipamentoDao(fonte);
        tecnicos = new TecnicoDao(fonte);
        servicos = new ServicoDao(fonte);
        ordens = new OrdemServicoService(fonte);
        migrar();
    }

    private void migrar() throws SQLException {
        banco.emTransacao(() -> {
            try (var stmt = sql.createStatement()) {
                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS integracao_snapshot (
                          tipo TEXT NOT NULL, id TEXT NOT NULL, revisao INTEGER NOT NULL,
                          instante TEXT NOT NULL, evento TEXT NOT NULL, operacao TEXT NOT NULL,
                          resultado TEXT, PRIMARY KEY (tipo, id)
                        )
                        """);
                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS integracao_replica (
                          tipo TEXT NOT NULL, id TEXT NOT NULL, revisao INTEGER NOT NULL,
                          PRIMARY KEY (tipo, id)
                        )
                        """);
                for (var tabela : TABELAS) {
                    for (String operacao : List.of("INSERT", "UPDATE", "DELETE")) {
                        if (tabela.tipo() == Evento.Tipo.ORDEM && operacao.equals("DELETE")) continue;
                        boolean excluir = operacao.equals("DELETE");
                        String id = excluir ? "OLD.id" : "NEW.id";
                        String emitir = tabela.tipo() == Evento.Tipo.ORDEM && !operacao.equals("INSERT")
                                ? "1" : semReplica(tabela.tipo(), id);
                        stmt.execute(gatilho(tabela.tabela(), operacao, emitir, tabela.tipo(), id,
                                excluir ? "DELETE" : "UPSERT"));
                    }
                    stmt.execute("""
                            INSERT OR IGNORE INTO integracao_snapshot
                            SELECT '%s', id, 1, %s, lower(hex(randomblob(16))), 'UPSERT', NULL
                            FROM %s WHERE %s
                            """.formatted(tabela.tipo(), dataSql(), tabela.tabela(), semReplica(tabela.tipo(), "id")));
                }
                for (String tabela : List.of("diagnostico", "item_ordem_servico")) {
                    for (String op : List.of("INSERT", "UPDATE", "DELETE")) {
                        String id = (op.equals("DELETE") ? "OLD" : "NEW") + ".ordem_servico_id";
                        stmt.execute(gatilho(tabela, op, "1", Evento.Tipo.ORDEM, id, "UPSERT"));
                    }
                }
                if ("true".equalsIgnoreCase(System.getenv("SATE_RECONCILIAR"))) {
                    stmt.execute("""
                            UPDATE integracao_snapshot
                            SET resultado = NULL, evento = lower(hex(randomblob(16)))
                            WHERE resultado IN ('APLICADO', 'ESGOTADO')
                            """);
                    stmt.execute("""
                            UPDATE integracao_cliente_outbox AS o
                            SET resultado = NULL, evento = lower(hex(randomblob(16)))
                            WHERE resultado IN ('APLICADO', 'ESGOTADO') AND revisao = (
                              SELECT MAX(a.revisao) FROM integracao_cliente_outbox a WHERE a.cliente = o.cliente
                            )
                            """);
                }
            }
            return null;
        });
    }

    private static String dataSql() {
        return "strftime('%Y-%m-%dT%H:%M:%fZ', 'now')";
    }

    private static String semReplica(Evento.Tipo tipo, String id) {
        return "NOT EXISTS (SELECT 1 FROM integracao_replica r WHERE r.tipo = '" + tipo + "' AND r.id = " + id + ")";
    }

    private static String gatilho(String tabela, String operacao, String condicao, Evento.Tipo tipo,
                                   String id, String evento) {
        return """
                CREATE TRIGGER IF NOT EXISTS integracao_snapshot_%s_%s AFTER %s ON %s WHEN %s
                BEGIN
                  INSERT INTO integracao_snapshot VALUES ('%s', %s, 1, %s,
                    lower(hex(randomblob(16))), '%s', NULL)
                  ON CONFLICT(tipo, id) DO UPDATE SET revisao = revisao + 1, instante = excluded.instante,
                    evento = excluded.evento, operacao = excluded.operacao, resultado = NULL;
                END
                """.formatted(tabela, operacao, operacao, tabela, condicao, tipo, id, dataSql(), evento);
    }

    @Override
    public List<Evento> pendentes() throws Exception {
        synchronized (banco.connectionSource()) {
            var eventos = new ArrayList<>(clientes.pendentes());
            try (var stmt = sql.createStatement(); var rows = stmt.executeQuery("""
                    SELECT * FROM integracao_snapshot WHERE resultado IS NULL
                    ORDER BY CASE tipo WHEN 'TECNICO' THEN 0 WHEN 'SERVICO' THEN 1 WHEN 'EQUIPAMENTO' THEN 2 ELSE 3 END,
                    instante, id LIMIT 100
                    """)) {
                while (rows.next()) {
                    var id = UUID.fromString(rows.getString("id"));
                    var tipo = Evento.Tipo.valueOf(rows.getString("tipo"));
                    var operacao = Evento.Operacao.valueOf(rows.getString("operacao"));
                    var uuid = UUID.fromString(rows.getString("evento")
                            .replaceFirst("(........)(....)(....)(....)(............)", "$1-$2-$3-$4-$5"));
                    var evento = AdaptadorRedis.evento(uuid, Evento.Origem.DESKTOP, rows.getLong("revisao"),
                            tipo, operacao, id, operacao == Evento.Operacao.DELETE ? null : snapshot(tipo, id));
                    eventos.add(new Evento(uuid, id, tipo, operacao, Evento.Origem.DESKTOP,
                            Instant.parse(rows.getString("instante")), 1, evento.revision(), null, evento.payload()));
                }
            }
            return eventos;
        }
    }

    private Canonico.Entidade snapshot(Evento.Tipo tipo, UUID id) throws SQLException {
        return switch (tipo) {
            case EQUIPAMENTO -> {
                var e = equipamentos.buscarPorId(id).orElseThrow();
                yield new Canonico.Equipamento(id, e.getTipo(), e.getMarca(), e.getModelo(),
                        e.getNumeroSerie(), e.getCliente().getId());
            }
            case TECNICO -> {
                var t = tecnicos.buscarPorId(id).orElseThrow();
                yield new Canonico.Tecnico(id, t.getNome(), t.getEspecialidade(), t.getTelefone(), t.getEmail());
            }
            case SERVICO -> {
                var s = servicos.buscarPorId(id).orElseThrow();
                yield new Canonico.Servico(id, s.getNome(), s.getDescricao(), s.getValorBase());
            }
            case ORDEM -> {
                var o = ordens.buscarCompleta(id).orElseThrow();
                var d = o.getDiagnostico();
                var diagnostico = d == null ? null
                        : new Canonico.Diagnostico(d.getId(), d.getDescricao(), d.getDataDiagnostico());
                var itens = o.getItens().stream().map(i -> new Canonico.Item(i.getId(), i.getServico().getId(),
                        i.getQuantidade(), i.getValorUnitario())).toList();
                yield new Canonico.Ordem(id, o.getEquipamento().getId(),
                        o.getTecnico() == null ? null : o.getTecnico().getId(), o.getDataAbertura(),
                        o.getDataConclusao(), o.getDescricaoProblema(), Canonico.Estado.valueOf(o.getStatus().name()),
                        o.getValorTotal(), diagnostico, itens);
            }
            case CLIENTE -> throw new IllegalArgumentException("Cliente usa a outbox existente.");
        };
    }

    @Override
    public void confirmar(AdaptadorRedis.Confirmacao ack) throws SQLException {
        clientes.confirmar(ack);
        synchronized (banco.connectionSource()) {
            try (var stmt = sql.prepareStatement("UPDATE integracao_snapshot SET resultado = ? WHERE evento = ?")) {
                stmt.setString(1, ack.resultado().name());
                stmt.setString(2, ack.eventId().toString().replace("-", ""));
                stmt.executeUpdate();
            }
        }
    }

    @Override
    public void aplicar(Evento evento, Canonico.Entidade dados) throws Exception {
        if (evento.entityType() == Evento.Tipo.CLIENTE) {
            clientes.aplicar(evento, dados);
            return;
        }
        boolean aplicado = banco.emTransacao(() -> aplicarReplica(evento, dados));
        if (!aplicado) throw new AdaptadorRedis.Conflito();
    }

    private boolean aplicarReplica(Evento evento, Canonico.Entidade dados) throws SQLException {
        UUID id = evento.entityId();
        var tipo = evento.entityType();
        long revisao;
        try (var stmt = sql.prepareStatement("SELECT revisao FROM integracao_replica WHERE tipo = ? AND id = ?")) {
            stmt.setString(1, tipo.name());
            stmt.setString(2, id.toString());
            try (var rows = stmt.executeQuery()) {
                revisao = rows.next() ? rows.getLong(1) : 0;
            }
        }
        if (revisao >= evento.revision()) return true;
        if (tipo == Evento.Tipo.EQUIPAMENTO && revisao == 0 && equipamentos.buscarPorId(id).isPresent()
                || tipo == Evento.Tipo.ORDEM && ordens.buscarPorId(id).isPresent()) return false;
        try (var stmt = sql.prepareStatement("""
                INSERT INTO integracao_replica VALUES (?, ?, ?)
                ON CONFLICT(tipo,id) DO UPDATE SET revisao=excluded.revisao
                """)) {
            stmt.setString(1, tipo.name());
            stmt.setString(2, id.toString());
            stmt.setLong(3, evento.revision());
            stmt.executeUpdate();
        }
        if (dados instanceof Canonico.Equipamento e) {
            var c = proprietarios.buscarPorId(e.clienteId()).orElseThrow(() -> new SQLException("Cliente pendente"));
            var modelo = new Equipamento(id, e.tipo(), e.marca(), e.modelo(), e.numeroSerie(), c);
            if (!equipamentos.atualizar(modelo)) equipamentos.inserir(modelo);
        } else if (dados instanceof Canonico.Ordem o) {
            new OrdemServicoService(banco.connectionSource(), Clock.fixed(o.dataAbertura(), ZoneOffset.UTC))
                    .abrir(id, o.equipamentoId(), o.descricaoProblema());
        } else {
            throw new IllegalArgumentException("Comando de réplica não suportado no Desktop.");
        }
        return true;
    }
}
