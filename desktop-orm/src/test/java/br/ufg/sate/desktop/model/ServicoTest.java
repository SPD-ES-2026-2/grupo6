package br.ufg.sate.desktop.model;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServicoTest {
    @Test void normalizaPrecoSemArredondar() {
        var servico = new Servico("Limpeza", "Descrição", new BigDecimal("15.2"));
        assertEquals(new BigDecimal("15.20"), servico.getValorBase());
        servico.atualizarValorBase(BigDecimal.ZERO);
        assertEquals(new BigDecimal("0.00"), servico.getValorBase());
    }

    @Test void rejeitaNegativoEFracaoDeCentavo() {
        assertThrows(IllegalArgumentException.class, () -> new Servico("Limpeza", "Descrição", new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> new Servico("Limpeza", "Descrição", new BigDecimal("1.001")));
    }
}
