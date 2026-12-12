package br.ufg.sate.desktop.persistence;

import br.ufg.sate.desktop.service.ClienteService;
import br.ufg.sate.integrador.Canais;
import br.ufg.sate.integrador.ContratoEventos;
import br.ufg.sate.integrador.Integrador;
import io.lettuce.core.RedisURI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class ClientesEntreBancosIT {

    @TempDir Path pasta;

    @Test
    void sincronizaCadastroNosDoisSentidosComBancosReais() throws Exception {
        String redis = obrigatoria("SATE_REDIS_TEST_URI");
        String mongo = obrigatoria("SATE_MONGODB_TEST_URI");
        assertTrue(URI.create(mongo).getPath().startsWith("/sate_test_"));
        var prefixo = new Canais("sate-it-" + UUID.randomUUID());
        Path arquivo = pasta.resolve("integracao.db");
        var contrato = new ContratoEventos();
        URI base = URI.create(obrigatoria("SATE_HTTP_TEST_BASE"));
        var builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-jar", obrigatoria("SATE_API_TEST_JAR"));
        builder.environment().put("SATE_MONGODB_URI", mongo);
        builder.environment().put("SATE_REDIS_URI", redis);
        builder.environment().put("SATE_REDIS_PREFIX", prefixo.prefixo());
        builder.environment().put("SATE_HTTP_PORT", Integer.toString(base.getPort()));
        builder.redirectErrorStream(true).redirectOutput(pasta.resolve("api.log").toFile());
        UUID preexistente;
        try (var antes = new DatabaseManager(arquivo)) {
            preexistente = new ClienteService(antes.connectionSource())
                    .cadastrar("Cliente preexistente", cpf(), "0000", "anterior@example.test").getId();
        }
        Process api = builder.start();

        try (var banco = new DatabaseManager(arquivo);
             var desktop = banco.integrarClientes(redis, prefixo.prefixo());
             var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()) {
            var clientes = new ClienteService(banco.connectionSource());
            var local = clientes.cadastrar("Cliente SQLite", cpf(), "0000", "sqlite@example.test");
            assertTrue(confirmado(arquivo, local.getId(), null));

            try (var integrador = new Integrador(RedisURI.create(redis), prefixo)) {
                aguardar(() -> get(http, base.resolve("/actuator/health")) == 200);
                var consulta = HttpRequest.newBuilder(base.resolve("/api/v1/clientes/" + local.getId())).GET().build();
                aguardar(() -> get(http, consulta.uri()) == 200);
                aguardar(() -> get(http, base.resolve("/api/v1/clientes/" + preexistente)) == 200);
                var lido = contrato.ler(http.send(consulta, HttpResponse.BodyHandlers.ofString()).body(), Map.class);
                assertEquals(local.getId().toString(), lido.get("id"));
                assertEquals(local.getCpf(), lido.get("cpf"));
                aguardar(() -> confirmado(arquivo, local.getId(), "APLICADO"));

                String body = contrato.escrever(Map.of("nome", "Cliente MongoDB", "cpf", cpf(),
                        "telefone", "0000", "email", "mongo@example.test"));
                var post = HttpRequest.newBuilder(base.resolve("/api/v1/clientes"))
                        .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
                var resposta = http.send(post, HttpResponse.BodyHandlers.ofString());
                assertEquals(201, resposta.statusCode());
                UUID remoto = UUID.fromString((String) contrato.ler(resposta.body(), Map.class).get("id"));
                aguardar(() -> clientes.buscarPorId(remoto).isPresent());
                assertEquals("Cliente MongoDB", clientes.buscarPorId(remoto).orElseThrow().getNome());
                assertFalse(confirmado(arquivo, remoto, null));
                assertThrows(br.ufg.sate.desktop.service.ServicoException.class, () -> clientes.excluir(remoto));

                clientes.atualizar(local.getId(), "Cliente SQLite atualizado", local.getCpf(), "0001",
                        "sqlite@example.test");
                aguardar(() -> leNome(http, consulta.uri(), contrato).equals("Cliente SQLite atualizado"));
            }
        } finally {
            api.destroy();
            if (!api.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)) api.destroyForcibly();
        }
        try (var reaberto = new DatabaseManager(arquivo)) {
            assertEquals(3, new ClienteService(reaberto.connectionSource()).listar().size());
        }
    }

    private static boolean confirmado(Path arquivo, UUID id, String resultado) {
        try (var sql = DriverManager.getConnection("jdbc:sqlite:" + arquivo);
             var stmt = sql.prepareStatement("SELECT resultado FROM integracao_cliente_outbox WHERE cliente = ?")) {
            stmt.setString(1, id.toString());
            try (var rows = stmt.executeQuery()) {
                return rows.next() && java.util.Objects.equals(resultado, rows.getString(1));
            }
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }

    private static String leNome(HttpClient http, URI url, ContratoEventos contrato) {
        try {
            var resposta = http.send(HttpRequest.newBuilder(url).GET().build(), HttpResponse.BodyHandlers.ofString());
            return resposta.statusCode() == 200 ? (String) contrato.ler(resposta.body(), Map.class).get("nome") : "";
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }

    private static int get(HttpClient http, URI url) {
        try {
            return http.send(HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(2)).GET().build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (java.io.IOException ex) {
            return 0;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
    }

    private static void aguardar(BooleanSupplier condicao) throws InterruptedException {
        long limite = System.nanoTime() + Duration.ofSeconds(60).toNanos();
        while (!condicao.getAsBoolean()) {
            if (System.nanoTime() >= limite) fail("Condição de integração não satisfeita no prazo");
            Thread.sleep(100);
        }
    }

    private static String obrigatoria(String chave) {
        return java.util.Objects.requireNonNull(System.getenv(chave), chave);
    }

    private static String cpf() {
        return "%011d".formatted(java.util.concurrent.ThreadLocalRandom.current().nextLong(100_000_000_000L));
    }
}
