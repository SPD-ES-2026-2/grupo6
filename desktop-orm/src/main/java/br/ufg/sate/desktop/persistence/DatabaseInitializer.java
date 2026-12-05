package br.ufg.sate.desktop.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Instala a versão inicial do esquema em uma transação de escrita. */
final class DatabaseInitializer {
    private static final int VERSAO = 1;

    private DatabaseInitializer() {
    }

    static void inicializar(Connection conexao) throws SQLException {
        List<String> definicoes = lerEsquema();
        conexao.setAutoCommit(false);
        try {
            int versao = DatabaseManager.pragma(conexao, "PRAGMA user_version");
            switch (versao) {
                case 0 -> {
                    if (!definicoesDoBanco(conexao).isEmpty()) {
                        throw new SQLException("Banco SQLite não vazio sem versão de esquema reconhecida.");
                    }
                    instalar(conexao, definicoes);
                }
                case VERSAO -> verificarEsquema(conexao, definicoes);
                default -> throw new SQLException("Versão incompatível do esquema SQLite: " + versao + ".");
            }
            conexao.commit();
        } catch (SQLException | RuntimeException e) {
            try {
                conexao.rollback();
            } catch (SQLException rollback) {
                e.addSuppressed(rollback);
            }
            throw e;
        }
        conexao.setAutoCommit(true);
    }

    private static List<String> lerEsquema() throws SQLException {
        try (var recurso = DatabaseInitializer.class.getResourceAsStream("/db/schema.sql")) {
            if (recurso == null) {
                throw new SQLException("Recurso db/schema.sql ausente.");
            }
            // O recurso é DDL controlado, sem literais ou comandos compostos com ponto e vírgula.
            String script = new String(recurso.readAllBytes(), StandardCharsets.UTF_8);
            return Arrays.stream(script.split(";")).map(String::strip).filter(sql -> !sql.isEmpty()).toList();
        } catch (IOException e) {
            throw new SQLException("Não foi possível ler o esquema SQLite.", e);
        }
    }

    private static Set<String> definicoesDoBanco(Connection conexao) throws SQLException {
        Set<String> definicoes = new HashSet<>();
        try (var stmt = conexao.createStatement();
             var resultado = stmt.executeQuery("SELECT sql FROM sqlite_schema WHERE name NOT GLOB 'sqlite_*'")) {
            while (resultado.next()) {
                definicoes.add(normalizar(resultado.getString(1)));
            }
        }
        return definicoes;
    }

    private static void verificarEsquema(Connection conexao, List<String> definicoes) throws SQLException {
        Set<String> encontradas = definicoesDoBanco(conexao);
        if (!definicoes.stream().map(DatabaseInitializer::normalizar).allMatch(encontradas::contains)) {
            throw new SQLException("O banco não corresponde ao esquema SQLite v1 e foi preservado.");
        }
    }

    private static String normalizar(String sql) {
        return sql.strip().replaceAll("\\s+", " ");
    }

    private static void instalar(Connection conexao, List<String> definicoes) throws SQLException {
        try (var stmt = conexao.createStatement()) {
            for (String sql : definicoes) {
                stmt.execute(sql);
            }
            stmt.execute("PRAGMA user_version = " + VERSAO);
        }
    }
}
