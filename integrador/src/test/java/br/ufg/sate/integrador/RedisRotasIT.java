package br.ufg.sate.integrador;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RedisRotasIT {

    @Test
    void publicaERecebeComandoPelasRotasNoRedisReal() throws Exception {
        String endereco = System.getenv("SATE_REDIS_TEST_URI");
        assertNotNull(endereco, "Configure SATE_REDIS_TEST_URI para o Redis isolado.");
        var uri = RedisURI.create(endereco);
        var canais = new Canais("teste-" + UUID.randomUUID());
        var mensagens = new LinkedBlockingQueue<String>();
        var cliente = RedisClient.create(uri);
        try (var integrador = new Integrador(uri, canais);
             var publicacao = cliente.connect();
             var assinatura = cliente.connectPubSub()) {
            assertEquals("PONG", publicacao.sync().ping());
            assinatura.addListener(new RedisPubSubAdapter<String, String>() {
                @Override
                public void message(String canal, String mensagem) {
                    mensagens.add(mensagem);
                }
            });
            assinatura.sync().subscribe(canais.comandos(Evento.Origem.API));
            assertEquals(1L, publicacao.sync().publish(canais.eventos(Evento.Origem.DESKTOP),
                    RotasTest.cliente("DESKTOP")));
            String comando = mensagens.poll(10, TimeUnit.SECONDS);
            assertNotNull(comando);
            assertTrue(comando.contains("\"destino\":\"API\""));
            var evento = new ContratoEventos().ler(comando, java.util.Map.class);
            var envelope = (java.util.Map<?, ?>) evento.get("evento");
            String id = (String) envelope.get("eventId");
            var fila = new EntregasPendentes(publicacao.sync(), canais);
            assertTrue(publicacao.sync().hexists(canais.comandos(Evento.Origem.API) + ":pendentes", id));
            fila.recuperar();
            assertEquals(comando, mensagens.poll(5, TimeUnit.SECONDS));
            fila.confirmar(new EntregasPendentes.Confirmacao(UUID.fromString(id), Evento.Origem.API,
                    EntregasPendentes.Resultado.APLICADO));
            assertFalse(publicacao.sync().hexists(canais.comandos(Evento.Origem.API) + ":pendentes", id));
            assertTrue(publicacao.sync().hexists(canais.comandos(Evento.Origem.API) + ":confirmados", id));
        } finally {
            cliente.shutdown();
        }
    }
}
