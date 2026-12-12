package br.ufg.sate.integrador;

import org.apache.camel.impl.DefaultCamelContext;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RotasTest {

    static String cliente(String origem) {
        String id = UUID.randomUUID().toString();
        return """
                {"eventId":"%s","entityId":"%s","entityType":"CLIENTE","operation":"CREATE",
                 "source":"%s","occurredAt":"2026-12-12T12:00:00Z","schemaVersion":1,"revision":1,
                 "payload":{"id":"%s","nome":"Cliente fictício","cpf":"00000000000",
                            "telefone":"0000","email":"cliente@example.test"}}
                """.formatted(UUID.randomUUID(), id, origem, id);
    }

    @Test
    void encaminhaNosDoisSentidos() throws Exception {
        var canais = new Canais("teste");
        Map<String, String> publicados = new LinkedHashMap<>();
        try (var camel = new DefaultCamelContext()) {
            camel.addRoutes(new Rotas(canais, publicados::put));
            camel.start();
            try (var produtor = camel.createProducerTemplate()) {
                produtor.sendBody(Rotas.DESKTOP, cliente("DESKTOP"));
                produtor.sendBody(Rotas.API, cliente("API"));
            }
        }
        var contrato = new ContratoEventos();
        for (var destino : Evento.Origem.values()) {
            var comando = contrato.ler(publicados.get(canais.comandos(destino)), Map.class);
            assertEquals(destino.name(), comando.get("destino"));
            assertEquals("00000000000", ((Map<?, ?>) comando.get("dados")).get("cpf"));
        }
    }

    @Test
    void rejeitaOrigemDivergenteEJsonMalformadoSemVazarDados() throws Exception {
        var canais = new Canais("teste");
        Map<String, String> publicados = new LinkedHashMap<>();
        try (var camel = new DefaultCamelContext()) {
            camel.addRoutes(new Rotas(canais, publicados::put));
            camel.start();
            try (var produtor = camel.createProducerTemplate()) {
                produtor.sendBody(Rotas.API, cliente("DESKTOP"));
                assertTrue(publicados.get(canais.erros()).contains("ENVELOPE_INVALIDO"));
                produtor.sendBody(Rotas.DESKTOP, "{texto particular");
                assertTrue(publicados.get(canais.erros()).contains("JSON_INVALIDO"));
                assertFalse(publicados.get(canais.erros()).contains("texto particular"));
            }
        }
        assertEquals(1, publicados.size());
    }
}
