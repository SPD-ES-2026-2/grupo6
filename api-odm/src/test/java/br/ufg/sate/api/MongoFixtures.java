package br.ufg.sate.api;

import br.ufg.sate.api.model.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

final class MongoFixtures {

    static final Instant ABERTURA = Instant.parse("2026-07-16T12:00:00.123Z");
    static final String NOME = "Cliente Fictício SATE";

    private MongoFixtures() {}

    static String uuid() {
        return UUID.randomUUID().toString();
    }

    static String cpf() {
        return String.format(Locale.ROOT, "%011d",
                Math.floorMod(UUID.randomUUID().getLeastSignificantBits(), 100_000_000_000L));
    }

    static ClienteDocument cliente() {
        return new ClienteDocument(uuid(), NOME, cpf(), "0000-0000", "teste@example.test");
    }

    static EquipamentoDocument equipamento(String clienteId) {
        return new EquipamentoDocument(uuid(), "Notebook", "Marca Fictícia", "Modelo A", "SATE-" + uuid(), clienteId);
    }

    static TecnicoDocument tecnico() {
        return new TecnicoDocument(uuid(), "Técnico Fictício", "Eletrônica", "0000-0000", "tecnico@example.test");
    }

    static ServicoDocument servico() {
        return new ServicoDocument(uuid(), "Limpeza Fictícia", "Inspeção interna", new BigDecimal("100.00"));
    }

    static OrdemServicoDocument ordemCompleta(String equipamentoId, String tecnicoId, String servicoId) {
        var diagnostico = new DiagnosticoEmbedded(uuid(), "Acúmulo de resíduos", ABERTURA.plusSeconds(1));
        var primeiroItem = new ItemOrdemServicoEmbedded(uuid(), servicoId, 2, new BigDecimal("80.00"));
        var segundoItem = new ItemOrdemServicoEmbedded(uuid(), servicoId, 1, new BigDecimal("12.50"));
        return new OrdemServicoDocument(uuid(), equipamentoId, tecnicoId, ABERTURA, ABERTURA.plusSeconds(10),
                "Aquecimento", StatusOrdemServico.CONCLUIDA, new BigDecimal("172.50"), diagnostico,
                List.of(primeiroItem, segundoItem));
    }
}
