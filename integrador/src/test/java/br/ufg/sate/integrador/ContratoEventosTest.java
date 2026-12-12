package br.ufg.sate.integrador;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ContratoEventosTest {
    private final ContratoEventos contrato = new ContratoEventos();

    @Test
    void preservaDiagnosticoItensValorEInstantesNoEventoDeOrdem() throws Exception {
        var instante = Instant.parse("2026-12-12T11:00:00.123Z");
        var item = new Canonico.Item(UUID.randomUUID(), UUID.randomUUID(), 2, new BigDecimal("12.50"));
        var ordem = new Canonico.Ordem(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                instante, instante.plusSeconds(1), "Falha", Canonico.Estado.ENTREGUE, new BigDecimal("25.00"),
                new Canonico.Diagnostico(UUID.randomUUID(), "Diagnóstico", instante), List.of(item));
        var evento = AdaptadorRedis.evento(UUID.randomUUID(), Evento.Origem.DESKTOP, 4, Evento.Tipo.ORDEM,
                Evento.Operacao.UPSERT, ordem.id(), ordem);
        var recebida = (Canonico.Ordem) contrato.validar(contrato.ler(contrato.escrever(evento)), Evento.Origem.DESKTOP);
        assertEquals(ordem.id(), recebida.id());
        assertEquals(ordem.diagnostico(), recebida.diagnostico());
        assertEquals(ordem.dataConclusao(), recebida.dataConclusao());
        assertEquals(ordem.itens().getFirst().servicoId(), recebida.itens().getFirst().servicoId());
        assertEquals(0, ordem.valorTotal().compareTo(recebida.valorTotal()));
    }

    @Test
    void recusaOrdemTecnicaPublicadaPelaApi() {
        var ordem = new Canonico.Ordem(UUID.randomUUID(), UUID.randomUUID(), null,
                Instant.EPOCH, null, "Falha", Canonico.Estado.EM_MANUTENCAO, BigDecimal.ZERO, null, List.of());
        var evento = AdaptadorRedis.evento(UUID.randomUUID(), Evento.Origem.API, 1, Evento.Tipo.ORDEM,
                Evento.Operacao.CREATE, ordem.id(), ordem);
        assertThrows(IllegalArgumentException.class, () -> contrato.validar(evento, Evento.Origem.API));
    }
}
