package br.ufg.sate.api.model;

import br.ufg.sate.api.mapper.ApiMapper;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class DocumentosTest {

    private final String id = UUID.randomUUID().toString();
    private final Instant agora = Instant.parse("2026-07-16T12:04:33.987654Z");

    @Test
    void normalizaCpfPreservandoZerosComAMesmaRegraDoDesktop() {
        assertThat(Valores.cpf(" 001.234.567-89 ")).isEqualTo("00123456789");
        assertThatIllegalArgumentException().isThrownBy(() -> Valores.cpf("1234567890"));
    }

    @Test
    void preservaUuidCanonicoEValidaRepresentacao() {
        assertThat(Valores.uuid(id.toUpperCase(java.util.Locale.ROOT))).isEqualTo(id);
        assertThatIllegalArgumentException().isThrownBy(() -> Valores.uuid("1-2-3-4-5"));
        assertThatIllegalArgumentException().isThrownBy(() -> Valores.uuid("0123456789abcdefabcdef01"));
    }

    @Test
    void dinheiroUsaDuasCasasEFaixaDeCentavos() {
        assertThat(Valores.dinheiro(new BigDecimal("12.5"))).isEqualTo(new BigDecimal("12.50"));
        assertThat(Valores.dinheiro(new BigDecimal("92233720368547758.07")))
                .isEqualTo(new BigDecimal("92233720368547758.07"));
        for (String valor : List.of("1.001", "-0.01", "92233720368547758.08")) {
            assertThatIllegalArgumentException().isThrownBy(() -> Valores.dinheiro(new BigDecimal(valor)));
        }
    }

    @Test
    void exigeQuantidadePositivaEConsistenciaDoTotal() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                new ItemOrdemServicoEmbedded(id, id, 0, BigDecimal.ONE));
        var item = new ItemOrdemServicoEmbedded(id, id, 2, new BigDecimal("12.50"));
        assertThatIllegalArgumentException().isThrownBy(() ->
                ordem(List.of(item), BigDecimal.ONE, null));
        assertThatIllegalArgumentException().isThrownBy(() ->
                ordem(List.of(item, item), new BigDecimal("50.00"), null));
    }

    @Test
    void rejeitaConclusaoAnteriorEAjustaPrecisaoTemporal() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                ordem(List.of(), BigDecimal.ZERO, agora.minusSeconds(1)));
        assertThat(ordem(List.of(), BigDecimal.ZERO, agora).dataAbertura())
                .isEqualTo(Instant.parse("2026-07-16T12:04:33.987Z"));
    }

    @Test
    void mapeadorMantemPrecoHistoricoECalculaSubtotalExato() {
        var item = new ItemOrdemServicoEmbedded(id, id, 2, new BigDecimal("12.50"));
        var dto = ApiMapper.ordem(ordem(List.of(item), new BigDecimal("25.00"), null));

        assertThat(dto.itens()).singleElement().satisfies(historico -> {
            assertThat(historico.servicoId()).isEqualTo(id);
            assertThat(historico.valorUnitario()).isEqualTo(new BigDecimal("12.50"));
            assertThat(historico.subtotal()).isEqualTo(new BigDecimal("25.00"));
        });
        assertThat(dto.diagnostico()).isNull();
    }

    private OrdemServicoDocument ordem(List<ItemOrdemServicoEmbedded> itens, BigDecimal total, Instant fim) {
        return new OrdemServicoDocument(id, id, null, agora, fim, "Descrição", StatusOrdemServico.ABERTA,
                total, null, itens);
    }
}
