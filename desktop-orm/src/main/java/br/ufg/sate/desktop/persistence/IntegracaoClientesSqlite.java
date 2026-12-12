package br.ufg.sate.desktop.persistence;

import br.ufg.sate.desktop.dao.ClienteDao;
import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.integrador.AdaptadorRedis;
import br.ufg.sate.integrador.Canonico;
import br.ufg.sate.integrador.Evento;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Outbox e metadados de réplica no mesmo arquivo dos cadastros. */
final class IntegracaoClientesSqlite implements AdaptadorRedis.Persistencia {
    private final DatabaseManager banco;
    private final Connection sql;
    private final ClienteDao clientes;

    IntegracaoClientesSqlite(DatabaseManager banco, Connection sql) throws SQLException {
        this.banco = banco;
        this.sql = sql;
        clientes = new ClienteDao(banco.connectionSource());
        banco.emTransacao(() -> {
            try (var stmt = sql.createStatement()) {
                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS integracao_cliente_outbox (
                          evento TEXT PRIMARY KEY, cliente TEXT NOT NULL, revisao INTEGER NOT NULL,
                          operacao TEXT NOT NULL, nome TEXT, cpf TEXT, telefone TEXT, email TEXT,
                          instante TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')), resultado TEXT
                        )
                        """);
                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS integracao_cliente_replica (
                          cliente TEXT PRIMARY KEY, revisao INTEGER NOT NULL
                        )
                        """);
                stmt.execute("""
                        CREATE INDEX IF NOT EXISTS integracao_cliente_por_revisao
                        ON integracao_cliente_outbox (cliente, revisao)
                        """);
                stmt.execute("""
                        INSERT INTO integracao_cliente_outbox
                        (evento, cliente, revisao, operacao, nome, cpf, telefone, email)
                        SELECT lower(hex(randomblob(16))), c.id, 1, 'CREATE', c.nome, c.cpf, c.telefone, c.email
                        FROM cliente c
                        WHERE NOT EXISTS (SELECT 1 FROM integracao_cliente_outbox o WHERE o.cliente = c.id)
                          AND NOT EXISTS (SELECT 1 FROM integracao_cliente_replica r WHERE r.cliente = c.id)
                        """);
                for (String operacao : List.of("INSERT", "UPDATE", "DELETE")) {
                    String linha = operacao.equals("DELETE") ? "OLD" : "NEW";
                    String tipo = operacao.equals("INSERT") ? "CREATE" : operacao;
                    stmt.execute("""
                            CREATE TRIGGER IF NOT EXISTS integracao_cliente_%s
                            AFTER %s ON cliente
                            WHEN NOT EXISTS (SELECT 1 FROM integracao_cliente_replica WHERE cliente = %s.id)
                            BEGIN
                              INSERT INTO integracao_cliente_outbox
                              (evento, cliente, revisao, operacao, nome, cpf, telefone, email)
                              VALUES (lower(hex(randomblob(16))), %s.id,
                                  coalesce((SELECT max(revisao) FROM integracao_cliente_outbox WHERE cliente = %s.id), 0) + 1,
                                  '%s', %s.nome, %s.cpf, %s.telefone, %s.email);
                            END
                            """.formatted(operacao, operacao, linha, linha, linha, tipo, linha, linha, linha, linha));
                }
            }
            return null;
        });
    }

    @Override
    public List<Evento> pendentes() throws SQLException {
        synchronized (banco.connectionSource()) {
            try (var stmt = sql.createStatement();
                 var rows = stmt.executeQuery("""
                         SELECT * FROM integracao_cliente_outbox o WHERE resultado IS NULL
                          AND NOT EXISTS (SELECT 1 FROM integracao_cliente_outbox a
                            WHERE a.cliente = o.cliente AND a.revisao < o.revisao AND a.resultado IS NULL)
                         ORDER BY rowid LIMIT 100
                         """)) {
                var eventos = new ArrayList<Evento>();
                while (rows.next()) {
                    var id = UUID.fromString(rows.getString("cliente"));
                    var operacao = Evento.Operacao.valueOf(rows.getString("operacao"));
                    var dados = operacao == Evento.Operacao.DELETE ? null : new Canonico.Cliente(id,
                            rows.getString("nome"), rows.getString("cpf"), rows.getString("telefone"),
                            rows.getString("email"));
                    var evento = AdaptadorRedis.cliente(uuidEvento(rows.getString("evento")), Evento.Origem.DESKTOP,
                            rows.getLong("revisao"), operacao, id, dados);
                    eventos.add(new Evento(evento.eventId(), id, evento.entityType(), operacao, evento.source(),
                            java.time.Instant.parse(rows.getString("instante")), 1, evento.revision(), null, evento.payload()));
                }
                return eventos;
            }
        }
    }

    private static UUID uuidEvento(String hex) {
        return UUID.fromString(hex.replaceFirst("(........)(....)(....)(....)(............)", "$1-$2-$3-$4-$5"));
    }

    @Override
    public void confirmar(AdaptadorRedis.Confirmacao ack) throws SQLException {
        synchronized (banco.connectionSource()) {
            try (var stmt = sql.prepareStatement("""
                    UPDATE integracao_cliente_outbox SET resultado = ? WHERE evento = ? AND resultado IS NULL
                    """)) {
                stmt.setString(1, ack.resultado().name());
                stmt.setString(2, ack.eventId().toString().replace("-", ""));
                stmt.executeUpdate();
            }
        }
    }

    @Override
    public void aplicar(Evento evento, Canonico.Entidade entidade) throws Exception {
        var dados = (Canonico.Cliente) entidade;
        boolean conflito = banco.emTransacao(() -> {
            UUID id = evento.entityId();
            long atual;
            try (var stmt = sql.prepareStatement("SELECT revisao FROM integracao_cliente_replica WHERE cliente = ?")) {
                stmt.setString(1, id.toString());
                try (var rows = stmt.executeQuery()) {
                    atual = rows.next() ? rows.getLong(1) : 0;
                }
            }
            if (atual >= evento.revision()) return false;
            var existente = clientes.buscarPorId(id);
            if (atual == 0 && existente.isPresent()) return true;
            if (dados != null && clientes.buscarPorCpf(dados.cpf()).filter(c -> !c.getId().equals(id)).isPresent()) {
                return true;
            }
            if (dados == null && existente.isPresent()) {
                try (var stmt = sql.prepareStatement("SELECT 1 FROM equipamento WHERE cliente_id = ? LIMIT 1")) {
                    stmt.setString(1, id.toString());
                    try (var rows = stmt.executeQuery()) {
                        if (rows.next()) return true;
                    }
                }
            }
            try (var stmt = sql.prepareStatement("""
                    INSERT INTO integracao_cliente_replica VALUES (?, ?)
                    ON CONFLICT(cliente) DO UPDATE SET revisao=excluded.revisao
                    """)) {
                stmt.setString(1, id.toString());
                stmt.setLong(2, evento.revision());
                stmt.executeUpdate();
            }
            if (dados == null) {
                clientes.excluir(id);
            } else {
                var cliente = new Cliente(id, dados.nome(), dados.cpf(), dados.telefone(), dados.email());
                if (existente.isEmpty()) clientes.inserir(cliente);
                else clientes.atualizar(cliente);
            }
            return false;
        });
        if (conflito) throw new AdaptadorRedis.Conflito();
    }
}
