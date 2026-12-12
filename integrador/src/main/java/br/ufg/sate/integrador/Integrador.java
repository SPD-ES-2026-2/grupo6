package br.ufg.sate.integrador;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import org.apache.camel.impl.DefaultCamelContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Inicializa o processo independente de roteamento. */
public final class Integrador implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(Integrador.class);
    private final RedisClient redis;
    private final DefaultCamelContext camel = new DefaultCamelContext();
    private final ThreadPoolExecutor processamento = new ThreadPoolExecutor(1, 1, 0,
            TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(256));
    private final java.util.concurrent.ScheduledExecutorService recuperacao = Executors.newSingleThreadScheduledExecutor();
    private boolean encerrado;

    public Integrador(RedisURI uri, Canais canais) throws Exception {
        redis = RedisClient.create(uri);
        try {
            var publicacao = redis.connect();
            var assinatura = redis.connectPubSub();
            var pendentes = new EntregasPendentes(publicacao.sync(), canais);
            var contrato = new ContratoEventos();
            camel.addRoutes(new Rotas(canais, (canal, json) -> publicacao.sync().publish(canal, json),
                    pendentes::encaminhar));
            camel.start();
            var produtor = camel.createProducerTemplate();
            assinatura.addListener(new RedisPubSubAdapter<String, String>() {
                @Override
                public void message(String canal, String mensagem) {
                    String rota = canal.equals(canais.eventos(Evento.Origem.DESKTOP)) ? Rotas.DESKTOP : Rotas.API;
                    try {
                        processamento.execute(() -> {
                            try {
                                if (canal.equals(canais.confirmacoes())) {
                                    pendentes.confirmar(contrato.ler(mensagem, EntregasPendentes.Confirmacao.class));
                                } else {
                                    produtor.sendBody(rota, mensagem);
                                }
                            } catch (Exception ex) {
                                LOG.warn("Falha de encaminhamento ({})", ex.getClass().getSimpleName());
                            }
                        });
                    } catch (RejectedExecutionException ex) {
                        LOG.warn("Fila de encaminhamento indisponível");
                    }
                }
            });
            assinatura.sync().subscribe(canais.eventos(Evento.Origem.DESKTOP), canais.eventos(Evento.Origem.API),
                    canais.confirmacoes());
            recuperacao.scheduleWithFixedDelay(() -> {
                try {
                    pendentes.recuperar();
                } catch (RuntimeException ex) {
                    LOG.warn("Falha no reenvio ({})", ex.getClass().getSimpleName());
                }
            }, 15, 15, TimeUnit.SECONDS);
        } catch (Exception ex) {
            close();
            throw ex;
        }
    }

    @Override
    public synchronized void close() {
        if (encerrado) {
            return;
        }
        encerrado = true;
        recuperacao.shutdownNow();
        processamento.shutdownNow();
        try {
            camel.stop();
        } finally {
            redis.shutdown();
        }
    }

    public static void main(String[] args) throws Exception {
        String endereco = System.getenv().getOrDefault("SATE_REDIS_URI", "redis://127.0.0.1:6379");
        RedisURI uri = RedisURI.create(endereco);
        uri.setTimeout(Duration.ofSeconds(5));
        Canais canais = new Canais(System.getenv().getOrDefault("SATE_REDIS_PREFIX", "sate"));
        var parar = new CountDownLatch(1);

        try (var integrador = new Integrador(uri, canais)) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                integrador.close();
                parar.countDown();
            }, "sate-encerramento"));
            LOG.info("Integrador ativo no prefixo {}", canais.prefixo());
            parar.await();
        }
    }
}
