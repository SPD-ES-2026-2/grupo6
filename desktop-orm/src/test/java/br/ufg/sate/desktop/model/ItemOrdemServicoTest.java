package br.ufg.sate.desktop.model;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemOrdemServicoTest {
    @Test void preservaPrecoHistoricoECalculaSubtotal() {
        var ordem = OrdemServicoTest.novaOrdem();
        var servico = new Servico("Limpeza", "Descrição", new BigDecimal("7.50"));
        var item = new ItemOrdemServico(ordem, servico, 3);
        servico.atualizarValorBase(new BigDecimal("9.50"));
        assertEquals(new BigDecimal("7.50"), item.getValorUnitario());
        assertEquals(new BigDecimal("22.50"), item.calcularSubtotal());
    }

    @Test void rejeitaQuantidadeEValorInvalidos() {
        var ordem = OrdemServicoTest.novaOrdem();
        var servico = new Servico("Limpeza", "Descrição", BigDecimal.TEN);
        assertThrows(IllegalArgumentException.class, () -> new ItemOrdemServico(ordem, servico, 0));
        assertThrows(IllegalArgumentException.class, () -> new ItemOrdemServico(ordem, servico, 1, new BigDecimal("-0.01")));
    }
}
