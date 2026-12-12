package br.ufg.sate.desktop.persistence;

import com.j256.ormlite.dao.DaoManager;
import com.j256.ormlite.jdbc.JdbcSingleConnectionSource;
import com.j256.ormlite.support.ConnectionSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.sqlite.SQLiteConfig;

/** Mantém uma conexão física SQLite por instância e fornece a fonte ORMLite aos DAOs. */
public final class DatabaseManager implements AutoCloseable {
    public static final Path CAMINHO_PADRAO = Path.of("data", "sate.db");
    private static final int BUSY_TIMEOUT_MILLIS = 5_000;

    private final Connection conexao;
    private final JdbcSingleConnectionSource fonte;

    /** Abre o banco indicado pela propriedade sate.db.path ou usa data/sate.db. */
    public DatabaseManager() throws SQLException {
        this(Path.of(System.getProperty("sate.db.path", CAMINHO_PADRAO.toString())));
    }

    /** Abre ou inicializa o banco no caminho fornecido, sem compartilhar recursos globais. */
    public DatabaseManager(Path caminho) throws SQLException {
        Path arquivo = Objects.requireNonNull(caminho, "caminho").toAbsolutePath().normalize();
        try {
            Files.createDirectories(arquivo.getParent());
        } catch (IOException e) {
            throw new SQLException("Não foi possível preparar o diretório do SQLite.", e);
        }

        // A URI protege caracteres especiais no caminho e mantém o banco no arquivo solicitado.
        String url = "jdbc:sqlite:" + arquivo.toUri().toASCIIString();
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(BUSY_TIMEOUT_MILLIS);
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        Connection aberta = config.createConnection(url);
        try {
            if (pragma(aberta, "PRAGMA foreign_keys") != 1) {
                throw new SQLException("A conexão SQLite não ativou as chaves estrangeiras.");
            }
            DatabaseInitializer.inicializar(aberta);
            fonte = new JdbcSingleConnectionSource(url, aberta);
        } catch (SQLException | RuntimeException e) {
            try {
                aberta.close();
            } catch (SQLException fechamento) {
                e.addSuppressed(fechamento);
            }
            throw e;
        }
        conexao = aberta;
    }

    /** Ativa a integração de clientes nesse banco quando uma URI foi configurada. */
    public br.ufg.sate.integrador.AdaptadorRedis integrarClientes(String uri, String prefixo) throws SQLException {
        var persistencia = new IntegracaoCadastrosSqlite(this, conexao);
        return new br.ufg.sate.integrador.AdaptadorRedis(uri, new br.ufg.sate.integrador.Canais(prefixo),
                br.ufg.sate.integrador.Evento.Origem.DESKTOP, persistencia);
    }

    /** Retorna a fonte compartilhada pelos DAOs. O gerenciador mantém a propriedade da conexão. */
    public ConnectionSource connectionSource() {
        synchronized (fonte) {
            try {
                if (!conexao.isClosed()) {
                    return fonte;
                }
            } catch (SQLException e) {
                throw new IllegalStateException("Não foi possível consultar o estado da conexão SQLite.", e);
            }
            throw new IllegalStateException("O gerenciador SQLite está fechado.");
        }
    }

    /** Consulta a configuração da conexão física usada pelos DAOs. */
    public boolean chavesEstrangeirasAtivas() throws SQLException {
        synchronized (fonte) {
            return pragma(conexao, "PRAGMA foreign_keys") == 1;
        }
    }

    /** Consulta a versão do esquema no arquivo conectado. */
    public int versaoEsquema() throws SQLException {
        synchronized (fonte) {
            return pragma(conexao, "PRAGMA user_version");
        }
    }

    /** Executa uma unidade atômica com a mesma fonte utilizada pelas operações DAO. */
    public <T> T emTransacao(Callable<T> operacao) throws SQLException {
        return Transacoes.executar(connectionSource(), operacao);
    }

    @Override
    public void close() throws SQLException {
        synchronized (fonte) {
            // JdbcSingleConnectionSource não fecha uma conexão fornecida pelo chamador.
            try {
                conexao.close();
            } finally {
                DaoManager.unregisterDaos(fonte);
            }
        }
    }

    static int pragma(Connection conexao, String consulta) throws SQLException {
        try (Statement stmt = conexao.createStatement(); var resultado = stmt.executeQuery(consulta)) {
            if (!resultado.next()) {
                throw new SQLException("PRAGMA SQLite sem resultado.");
            }
            return resultado.getInt(1);
        }
    }
}
