package br.ufg.sate.desktop.persistence;

import br.ufg.sate.desktop.dao.ClienteDao;
import br.ufg.sate.desktop.dao.EquipamentoDao;
import br.ufg.sate.desktop.dao.ItemOrdemServicoDao;
import br.ufg.sate.desktop.dao.OrdemServicoDao;
import br.ufg.sate.desktop.dao.ServicoDao;
import br.ufg.sate.desktop.model.Cliente;
import br.ufg.sate.desktop.model.Equipamento;
import br.ufg.sate.desktop.model.ItemOrdemServico;
import br.ufg.sate.desktop.model.OrdemServico;
import br.ufg.sate.desktop.model.Servico;
import br.ufg.sate.desktop.model.StatusOrdemServico;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteErrorCode;
import org.sqlite.SQLiteException;

import static org.junit.jupiter.api.Assertions.*;

class EsquemaSqliteTest {
    @TempDir Path temporario;
    private DatabaseManager banco;
    private Connection sql;
    private Cliente cliente;
    private Equipamento equipamento;
    private OrdemServicoDao ordens;
    private ServicoDao servicos;
    private ItemOrdemServicoDao itens;

    @BeforeEach
    void preparar() throws SQLException {
        Path arquivo = temporario.resolve("banco com espaço #.db");
        banco = new DatabaseManager(arquivo);
        var fonte = banco.connectionSource();
        cliente = new Cliente(UUID.randomUUID(), "Cliente", "00123456789", "01", "cliente@example.test");
        new ClienteDao(fonte).inserir(cliente);
        equipamento = new Equipamento("Notebook", "Marca", "Modelo", "001", cliente);
        new EquipamentoDao(fonte).inserir(equipamento);
        ordens = new OrdemServicoDao(fonte);
        servicos = new ServicoDao(fonte);
        itens = new ItemOrdemServicoDao(fonte);
        sql = DriverManager.getConnection("jdbc:sqlite:" + arquivo.toUri().toASCIIString());
        try (var stmt = sql.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
        }
    }

    @AfterEach
    void fechar() throws SQLException {
        try {
            if (sql != null) {
                sql.close();
            }
        } finally {
            if (banco != null) {
                banco.close();
            }
        }
    }

    @Test
    void verificaTiposReaisDeUuidCentavosEOpcionalTemporal() throws SQLException {
        var preco = BigDecimal.valueOf(Long.MAX_VALUE, 2);
        var servico = new Servico("Catálogo", "Descrição", preco);
        servicos.inserir(servico);
        assertEquals(preco, servicos.buscarPorId(servico.getId()).orElseThrow().getValorBase());
        try (var stmt = sql.createStatement();
             var rs = stmt.executeQuery("SELECT id, typeof(id), valor_base, typeof(valor_base) FROM servico")) {
            assertTrue(rs.next());
            assertEquals(servico.getId().toString(), rs.getString(1));
            assertEquals("text", rs.getString(2));
            assertEquals(Long.MAX_VALUE, rs.getLong(3));
            assertEquals("integer", rs.getString(4));
        }

        var abertura = Instant.EPOCH.minusMillis(1);
        var ordem = ordem(abertura);
        var lida = ordens.buscarPorId(ordem.getId()).orElseThrow();
        assertEquals(ordem.getId(), lida.getId());
        assertEquals(abertura, lida.getDataAbertura());
        assertNull(lida.getDataConclusao());
        verificarDatas(-1, "null", null);
        ordem.alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        ordens.atualizar(ordem);
        ordem.alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        ordens.atualizar(ordem);
        ordem.aprovarOrcamentoEIniciarManutencao();
        ordens.atualizar(ordem);
        ordem.concluir(Instant.EPOCH);
        ordens.atualizar(ordem);
        assertEquals(Instant.EPOCH, ordens.buscarPorId(ordem.getId()).orElseThrow().getDataConclusao());
        verificarDatas(-1, "integer", 0L);
    }

    @Test
    void roundTripOrmDosSeteEstadosComSqlTextual() throws SQLException {
        var ordem = ordem(Instant.EPOCH);
        verificarEstado(ordem, StatusOrdemServico.ABERTA);
        ordem.alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        ordens.atualizar(ordem);
        verificarEstado(ordem, StatusOrdemServico.EM_DIAGNOSTICO);
        ordem.alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        ordens.atualizar(ordem);
        verificarEstado(ordem, StatusOrdemServico.AGUARDANDO_APROVACAO);
        ordem.aprovarOrcamentoEIniciarManutencao();
        ordens.atualizar(ordem);
        verificarEstado(ordem, StatusOrdemServico.EM_MANUTENCAO);
        ordem.concluir(Instant.EPOCH);
        ordens.atualizar(ordem);
        verificarEstado(ordem, StatusOrdemServico.CONCLUIDA);
        ordem.alterarStatus(StatusOrdemServico.ENTREGUE);
        ordens.atualizar(ordem);
        verificarEstado(ordem, StatusOrdemServico.ENTREGUE);
        var cancelada = ordem(Instant.EPOCH);
        cancelada.alterarStatus(StatusOrdemServico.CANCELADA);
        ordens.atualizar(cancelada);
        verificarEstado(cancelada, StatusOrdemServico.CANCELADA);
    }

    @Test
    void sqliteRejeitaDiretamenteValoresInvalidos() throws SQLException {
        var ordem = ordem(Instant.EPOCH);
        var servico = new Servico("Catálogo", "Descrição", new BigDecimal("10.00"));
        servicos.inserir(servico);
        var item = new ItemOrdemServico(ordem, servico, 1);
        itens.inserir(item);
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_NOTNULL, "UPDATE cliente SET nome = NULL");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE cliente SET cpf = '001.234.567-89'");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK,
                "INSERT INTO tecnico VALUES ('id-invalido', 'Nome', 'Placas', '01', 't@example.test')");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK,
                "INSERT INTO tecnico VALUES (?, 'Nome', 'Placas', '01', 't@example.test')",
                UUID.randomUUID() + String.valueOf((char) 0));
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE servico SET valor_base = -1");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_DATATYPE, "UPDATE servico SET valor_base = 10.5");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE item_ordem_servico SET quantidade = 0");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE item_ordem_servico SET quantidade = 2147483648");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE item_ordem_servico SET valor_unitario = -1");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE ordem_servico SET valor_total = -1");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE ordem_servico SET status = 'DESCONHECIDO'");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK,
                "UPDATE ordem_servico SET status = 'CONCLUIDA', data_conclusao = -1");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_CHECK, "UPDATE ordem_servico SET status = 'CONCLUIDA'");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_DATATYPE, "UPDATE ordem_servico SET data_abertura = 'ontem'");
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY,
                "UPDATE ordem_servico SET equipamento_id = ?", UUID.randomUUID().toString());
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY,
                "UPDATE ordem_servico SET tecnico_id = ?", UUID.randomUUID().toString());
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY,
                "UPDATE item_ordem_servico SET servico_id = ?", UUID.randomUUID().toString());
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY,
                "UPDATE item_ordem_servico SET ordem_servico_id = ?", UUID.randomUUID().toString());
        rejeitar(SQLiteErrorCode.SQLITE_CONSTRAINT_FOREIGNKEY,
                "INSERT INTO diagnostico VALUES (?, ?, 'Descrição', 0)",
                UUID.randomUUID().toString(), UUID.randomUUID().toString());
        assertEquals(new BigDecimal("10.00"), ordens.buscarCompleta(ordem.getId()).orElseThrow().getValorTotal());
    }

    @Test
    void confirmaIndicesEFksSemOrfaos() throws SQLException {
        Set<String> indices = new HashSet<>();
        try (var stmt = sql.createStatement();
             var rs = stmt.executeQuery("SELECT name FROM sqlite_schema WHERE type = 'index' AND sql IS NOT NULL")) {
            while (rs.next()) {
                indices.add(rs.getString(1));
            }
        }
        assertEquals(Set.of("idx_equipamento_cliente", "idx_ordem_equipamento_abertura",
                "idx_ordem_tecnico_abertura", "idx_ordem_status_abertura", "idx_item_ordem", "idx_item_servico"), indices);
        try (var stmt = sql.createStatement(); var rs = stmt.executeQuery("PRAGMA foreign_key_check")) {
            assertFalse(rs.next());
        }
    }

    @Test
    void totalForaDoLimiteDesfazInclusaoDoItem() throws SQLException {
        var ordem = ordem(Instant.EPOCH);
        var servico = new Servico("Catálogo", "Descrição", BigDecimal.valueOf(Long.MAX_VALUE, 2));
        servicos.inserir(servico);
        var item = new ItemOrdemServico(ordem, servico, 2);
        var falha = assertThrows(SQLException.class, () -> itens.inserir(item));
        assertInstanceOf(IllegalArgumentException.class, falha.getCause());
        assertTrue(itens.buscarPorId(item.getId()).isEmpty());
        assertEquals(new BigDecimal("0.00"), ordens.buscarCompleta(ordem.getId()).orElseThrow().getValorTotal());
    }

    @Test
    void falhaAninhadaNaoContaminaTransacaoExternaQueATrata() throws SQLException {
        var ordem = ordem(Instant.EPOCH);
        var servico = new Servico("Catálogo", "Descrição", BigDecimal.valueOf(Long.MAX_VALUE, 2));
        servicos.inserir(servico);
        var invalido = new ItemOrdemServico(ordem, servico, 2);
        var valido = new ItemOrdemServico(ordem, servico, 1, BigDecimal.ONE);
        banco.emTransacao(() -> {
            assertThrows(SQLException.class, () -> itens.inserir(invalido));
            itens.inserir(valido);
            return null;
        });
        assertTrue(itens.buscarPorId(invalido.getId()).isEmpty());
        assertTrue(itens.buscarPorId(valido.getId()).isPresent());
        assertEquals(new BigDecimal("1.00"), ordens.buscarCompleta(ordem.getId()).orElseThrow().getValorTotal());
    }

    private OrdemServico ordem(Instant instante) throws SQLException {
        var ordem = new OrdemServico(equipamento, instante, "Descrição");
        ordens.inserir(ordem);
        return ordem;
    }

    private void verificarDatas(long abertura, String tipoConclusao, Long conclusao) throws SQLException {
        try (var stmt = sql.createStatement();
             var rs = stmt.executeQuery("SELECT data_abertura, typeof(data_abertura), data_conclusao, typeof(data_conclusao) FROM ordem_servico")) {
            assertTrue(rs.next());
            assertEquals(abertura, rs.getLong(1));
            assertEquals("integer", rs.getString(2));
            long valorConclusao = rs.getLong(3);
            assertEquals(conclusao, rs.wasNull() ? null : Long.valueOf(valorConclusao));
            assertEquals(tipoConclusao, rs.getString(4));
        }
    }

    private void verificarEstado(OrdemServico ordem, StatusOrdemServico estado) throws SQLException {
        assertEquals(estado, ordens.buscarPorId(ordem.getId()).orElseThrow().getStatus());
        try (var stmt = sql.prepareStatement("SELECT status, typeof(status) FROM ordem_servico WHERE id = ?")) {
            stmt.setString(1, ordem.getId().toString());
            try (var rs = stmt.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(estado.name(), rs.getString(1));
                assertEquals("text", rs.getString(2));
            }
        }
    }

    private void rejeitar(SQLiteErrorCode codigo, String comando, String... parametros) throws SQLException {
        try (var stmt = sql.prepareStatement(comando)) {
            for (int i = 0; i < parametros.length; i++) {
                stmt.setString(i + 1, parametros[i]);
            }
            var falha = assertThrows(SQLiteException.class, stmt::executeUpdate);
            assertEquals(codigo, falha.getResultCode(), comando);
        }
    }
}
