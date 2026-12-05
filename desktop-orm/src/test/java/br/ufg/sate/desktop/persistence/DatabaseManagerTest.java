package br.ufg.sate.desktop.persistence;

import br.ufg.sate.desktop.dao.ClienteDao;
import br.ufg.sate.desktop.model.Cliente;
import com.j256.ormlite.dao.DaoManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseManagerTest {
    @TempDir Path temporario;

    @Test
    void criaBancoComSeteTabelasEReabreSemPerderRegistros() throws Exception {
        Path arquivo = temporario.resolve("subpasta/teste.db");
        var cliente = new Cliente("Cliente", "00123456789", "01", "cliente@example.test");
        try (var banco = new DatabaseManager(arquivo)) {
            assertTrue(Files.isRegularFile(arquivo));
            assertEquals(1, banco.versaoEsquema());
            assertTrue(banco.chavesEstrangeirasAtivas());
            new ClienteDao(banco.connectionSource()).inserir(cliente);
        }
        try (var banco = new DatabaseManager(arquivo);
             var leitura = DriverManager.getConnection("jdbc:sqlite:" + arquivo);
             var stmt = leitura.createStatement();
             var rs = stmt.executeQuery("SELECT name FROM sqlite_schema WHERE type = 'table'")) {
            Set<String> tabelas = new HashSet<>();
            while (rs.next()) {
                tabelas.add(rs.getString(1));
            }
            assertEquals(Set.of("cliente", "equipamento", "tecnico", "servico",
                    "ordem_servico", "diagnostico", "item_ordem_servico"), tabelas);
            assertTrue(banco.chavesEstrangeirasAtivas());
            assertEquals(cliente, new ClienteDao(banco.connectionSource()).buscarPorId(cliente.getId()).orElseThrow());
        }
    }

    @Test
    void isolaArquivosEFechaAConexaoFisica() throws Exception {
        Path arquivo = temporario.resolve("a.db");
        try (var primeiro = new DatabaseManager(arquivo);
             var segundo = new DatabaseManager(temporario.resolve("b.db"))) {
            var fonte = primeiro.connectionSource();
            var dao = new ClienteDao(fonte);
            assertNotNull(DaoManager.lookupDao(fonte, Cliente.class));
            dao.inserir(new Cliente("Cliente", "00123456789", "01", "cliente@example.test"));
            assertTrue(new ClienteDao(segundo.connectionSource()).listar().isEmpty());
            primeiro.close();
            assertNull(DaoManager.lookupDao(fonte, Cliente.class));
            assertThrows(SQLException.class, dao::listar);
            assertThrows(IllegalStateException.class, primeiro::connectionSource);
            Files.delete(arquivo);
        }
    }

    @Test
    void recusaEsquemaV1AdulteradoSemRecriarOIndiceOuApagarRegistros() throws Exception {
        Path arquivo = temporario.resolve("alterado.db");
        try (var banco = new DatabaseManager(arquivo)) {
            new ClienteDao(banco.connectionSource()).inserir(
                    new Cliente("Cliente", "00123456789", "01", "cliente@example.test"));
        }
        try (var sql = DriverManager.getConnection("jdbc:sqlite:" + arquivo); var stmt = sql.createStatement()) {
            stmt.execute("DROP INDEX idx_item_servico");
            assertThrows(SQLException.class, () -> new DatabaseManager(arquivo));
            try (var rs = stmt.executeQuery("SELECT COUNT(*) FROM cliente")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
            try (var rs = stmt.executeQuery("SELECT 1 FROM sqlite_schema WHERE name = 'idx_item_servico'")) {
                assertFalse(rs.next());
            }
        }
    }

    @Test
    void recusaBancoIncompativelSemModificarObjetosExistentes() throws Exception {
        Path arquivo = temporario.resolve("antigo.db");
        String url = "jdbc:sqlite:" + arquivo;
        try (var conexao = DriverManager.getConnection(url); var stmt = conexao.createStatement()) {
            stmt.execute("CREATE TABLE legado (valor TEXT)");
            stmt.execute("INSERT INTO legado VALUES ('preservado')");
            assertThrows(SQLException.class, () -> new DatabaseManager(arquivo));
            stmt.execute("PRAGMA user_version = 2");
            assertThrows(SQLException.class, () -> new DatabaseManager(arquivo));
            try (var rs = stmt.executeQuery("SELECT valor FROM legado")) {
                assertTrue(rs.next());
                assertEquals("preservado", rs.getString(1));
            }
        }
    }
}
