package br.ufg.sate.integrador;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Traduz eventos validados para comandos de réplica no canal oposto. */
public final class Rotas extends RouteBuilder {

    public static final String DESKTOP = "direct:desktop-event";
    public static final String API = "direct:api-event";
    private static final Logger LOG = LoggerFactory.getLogger(Rotas.class);

    private final Canais canais;
    private final BiConsumer<String, String> publicar;
    private final Encaminhamento encaminhar;
    private final ContratoEventos contrato = new ContratoEventos();

    public Rotas(Canais canais, BiConsumer<String, String> publicar) {
        this(canais, publicar, (destino, id, comando) -> publicar.accept(canais.comandos(destino), comando));
    }

    Rotas(Canais canais, BiConsumer<String, String> publicar, Encaminhamento encaminhar) {
        this.encaminhar = encaminhar;
        this.canais = canais;
        this.publicar = publicar;
    }

    @Override
    public void configure() {
        onException(JsonProcessingException.class, IllegalArgumentException.class)
                .handled(true).process(this::registrarRejeicao);
        from(DESKTOP).routeId("desktop-para-api")
                .process(exchange -> traduzir(exchange, Evento.Origem.DESKTOP))
                .process(exchange -> publicar(exchange, Evento.Origem.API));
        from(API).routeId("api-para-desktop")
                .process(exchange -> traduzir(exchange, Evento.Origem.API))
                .process(exchange -> publicar(exchange, Evento.Origem.DESKTOP));
    }

    private void traduzir(Exchange exchange, Evento.Origem origem) throws JsonProcessingException {
        Evento evento = contrato.ler(exchange.getMessage().getBody(String.class));
        exchange.setProperty("evento", evento);
        var entidade = contrato.validar(evento, origem);
        exchange.getMessage().setBody(contrato.escrever(new Comando(origem.destino(), evento, entidade)));
    }

    private void publicar(Exchange exchange, Evento.Origem destino) {

        Evento evento = exchange.getProperty("evento", Evento.class);
        encaminhar.enviar(destino, evento.eventId(), exchange.getMessage().getBody(String.class));
        LOG.info("Evento {} encaminhado para {}", evento.eventId(), destino);
    }

    private void registrarRejeicao(Exchange exchange) throws JsonProcessingException {
        Evento evento = exchange.getProperty("evento", Evento.class);
        var causa = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
        String categoria = causa instanceof JsonProcessingException ? "JSON_INVALIDO" : causa.getMessage();
        LOG.warn("Evento rejeitado, ID {}, categoria {}", evento == null ? null : evento.eventId(), categoria);
        publicar.accept(canais.erros(), contrato.escrever(new Rejeicao(
                evento == null ? null : evento.eventId(), evento == null ? null : evento.entityId(),
                evento == null ? null : evento.source(), evento == null || evento.source() == null
                ? null : evento.source().destino(), evento == null ? null : evento.operation(),
                categoria, 1, Instant.now())));
    }

    @FunctionalInterface
    interface Encaminhamento {
        void enviar(Evento.Origem destino, UUID id, String comando);
    }

    public record Comando(Evento.Origem destino, Evento evento, Canonico.Entidade dados) {}

    private record Rejeicao(UUID eventId, UUID entityId, Evento.Origem origem, Evento.Origem destino,
                            Evento.Operacao operacao, String categoria, int tentativas, Instant instante) {}
}
