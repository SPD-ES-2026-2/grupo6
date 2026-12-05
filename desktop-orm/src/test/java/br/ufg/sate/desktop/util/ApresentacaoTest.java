package br.ufg.sate.desktop.util;

import br.ufg.sate.desktop.model.StatusOrdemServico;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApresentacaoTest {
    @Test
    void converteEFormataMoedaSemPontoFlutuante() {
        assertEquals(new BigDecimal("1234.50"), Formatos.lerMoeda("R$ 1.234,50"));
        assertEquals(new BigDecimal("10.70"), Formatos.lerMoeda("10,7"));
        assertEquals("R$ 100,00", Formatos.moeda(new BigDecimal("100.00")));
    }

    @Test
    void rejeitaValorNegativoFracaoDeCentavoETextoAmbiguo() {
        for (String entrada : new String[]{"-1,00", "1,001", "1.23", "abc", ""}) {
            assertThrows(IllegalArgumentException.class, () -> Formatos.lerMoeda(entrada));
        }
        assertThrows(IllegalArgumentException.class, () -> Formatos.lerMoeda("92233720368547758,08"));
    }

    @Test
    void apresentaDataNoFusoEscolhidoEEstadoEmPortugues() {
        assertEquals("10/05/2026 12:30", Formatos.data(Instant.parse("2026-05-10T15:30:00Z"), ZoneId.of("America/Sao_Paulo")));
        assertEquals("—", Formatos.data(null));
        assertEquals("Aguardando aprovação", Formatos.estado(StatusOrdemServico.AGUARDANDO_APROVACAO));
    }

    @Test
    void mapeiaSomenteAcoesAutorizadasParaCadaEstado() {
        assertTrue(AcoesOrdem.de(StatusOrdemServico.ABERTA).iniciar());
        assertFalse(AcoesOrdem.de(StatusOrdemServico.ABERTA).aprovar());
        assertTrue(AcoesOrdem.de(StatusOrdemServico.EM_DIAGNOSTICO).apresentar());
        assertTrue(AcoesOrdem.de(StatusOrdemServico.AGUARDANDO_APROVACAO).aprovar());
        assertFalse(AcoesOrdem.de(StatusOrdemServico.EM_MANUTENCAO).editarItens());
        assertTrue(AcoesOrdem.de(StatusOrdemServico.EM_MANUTENCAO).concluir());
        assertTrue(AcoesOrdem.de(StatusOrdemServico.CONCLUIDA).entregar());
        assertFalse(AcoesOrdem.de(StatusOrdemServico.ENTREGUE).atribuir());
        assertFalse(AcoesOrdem.de(StatusOrdemServico.CANCELADA).cancelar());
    }
}
