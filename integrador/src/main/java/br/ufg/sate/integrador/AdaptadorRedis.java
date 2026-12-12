package br.ufg.sate.integrador;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Transporte compartilhado pelos adaptadores. Cada aplicação controla a própria persistência. */
public final class AdaptadorRedis implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorRedis.class);

    public interface Persistencia {
        List<Evento> pendentes() throws Exception;
        void confirmar(Confirmacao confirmacao) throws Exception;
        void aplicar(Evento evento, Canonico.Entidade entidade) throws Exception;
    }

    public record Confirmacao(UUID eventId, Evento.Origem destino, Resultado resultado) {}
    public enum Resultado { APLICADO, REJEITADO, ESGOTADO }

    public static final class Conflito extends Exception {}

    private record Mensagem(String canal, String corpo) {}
    private record Comando(Evento.Origem destino, Evento evento, com.fasterxml.jackson.databind.JsonNode dados) {}

    private static final ContratoEventos CONTRATO = new ContratoEventos();
    private final ArrayBlockingQueue<Mensagem> mensagens = new ArrayBlockingQueue<>(256);
    private final java.util.concurrent.ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final RedisClient redis;

    public AdaptadorRedis(String uri, Canais canais, Evento.Origem origem, Persistencia persistencia) {
        redis = RedisClient.create(RedisURI.create(uri));
        executor.scheduleWithFixedDelay(new Runnable() {
            private io.lettuce.core.api.StatefulRedisConnection<String, String> comandos;
            private io.lettuce.core.pubsub.StatefulRedisPubSubConnection<String, String> assinatura;

            @Override
            public void run() {
                try {
                    if (comandos == null || !comandos.isOpen()) {
                        comandos = redis.connect();
                    }
                    if (assinatura == null || !assinatura.isOpen()) {
                        assinar();
                    }
                    for (int i = 0; i < 256; i++) {
                        Mensagem mensagem = mensagens.poll();
                        if (mensagem == null) break;
                        try {
                            processar(mensagem);
                        } catch (Exception ex) {
                            LOG.warn("Falha ao processar mensagem ({})", ex.getClass().getSimpleName());
                        }
                    }
                    for (Evento evento : persistencia.pendentes()) {
                        comandos.sync().publish(canais.eventos(origem), CONTRATO.escrever(evento));
                    }
                } catch (Exception ex) {
                    LOG.warn("Integração temporariamente indisponível ({})", ex.getClass().getSimpleName());
                }
            }

            private void assinar() {
                var conexao = redis.connectPubSub();
                try {
                    conexao.addListener(new RedisPubSubAdapter<String, String>() {
                        @Override
                        public void message(String canal, String corpo) {
                            if (!mensagens.offer(new Mensagem(canal, corpo))) {
                                LOG.warn("Fila do adaptador cheia, aguardando reenvio");
                            }
                        }
                    });
                    conexao.sync().subscribe(canais.comandos(origem), canais.confirmacoes());
                    assinatura = conexao;
                } catch (RuntimeException ex) {
                    conexao.close();
                    throw ex;
                }
            }

            private void processar(Mensagem mensagem) throws Exception {
                if (mensagem.canal().equals(canais.confirmacoes())) {
                    var ack = CONTRATO.ler(mensagem.corpo(), Confirmacao.class);
                    if (ack != null && ack.destino() == origem.destino() && ack.eventId() != null
                            && ack.resultado() != null) persistencia.confirmar(ack);
                    return;
                }
                var comando = CONTRATO.ler(mensagem.corpo(), Comando.class);
                if (comando == null || comando.destino() != origem || comando.evento() == null) return;
                Evento evento = comando.evento();

                var entidade = CONTRATO.validar(evento, origem.destino());
                Resultado resultado = Resultado.APLICADO;
                try {
                    persistencia.aplicar(evento, entidade);
                } catch (Conflito ex) {
                    resultado = Resultado.REJEITADO;
                    LOG.warn("Conflito no evento {}", evento.eventId());
                }
                comandos.sync().publish(canais.confirmacoes(),
                        CONTRATO.escrever(new Confirmacao(evento.eventId(), origem, resultado)));
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    public static Evento cliente(UUID eventId, Evento.Origem origem, long revisao, Evento.Operacao operacao,
                                 UUID id, Canonico.Cliente cliente) {
        return evento(eventId, origem, revisao, Evento.Tipo.CLIENTE, operacao, id, cliente);
    }

    public static Evento evento(UUID eventId, Evento.Origem origem, long revisao, Evento.Tipo tipo,
                                 Evento.Operacao operacao, UUID id, Canonico.Entidade entidade) {
        return new Evento(eventId, id, tipo, operacao, origem,
                Instant.now().truncatedTo(ChronoUnit.MILLIS), 1, revisao, null,
                CONTRATO.payload(entidade));
    }

    @Override
    public void close() {
        executor.shutdownNow();
        redis.shutdown();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
