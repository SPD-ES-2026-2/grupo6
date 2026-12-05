package br.ufg.sate.desktop.model;


import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiagnosticoTest {
    @Test void registraNoMaximoUmDiagnosticoDaPropriaOrdem() {
        var ordem = OrdemServicoTest.novaOrdem();
        var data = ordem.getDataAbertura();
        var diagnostico = new Diagnostico(ordem, "Aquecimento", data);
        assertSame(ordem, diagnostico.getOrdemServico());
        assertThrows(IllegalArgumentException.class, () -> ordem.registrarDiagnostico(new Diagnostico(OrdemServicoTest.novaOrdem(), "Outro", data)));
        ordem.registrarDiagnostico(diagnostico);
        assertSame(diagnostico, ordem.getDiagnostico());
        assertThrows(IllegalStateException.class, () -> ordem.registrarDiagnostico(new Diagnostico(ordem, "Outro", data)));
    }

    @Test void rejeitaValoresObrigatoriosAusentes() {
        var ordem = OrdemServicoTest.novaOrdem();
        assertThrows(IllegalArgumentException.class, () -> new Diagnostico(null, "Aquecimento", ordem.getDataAbertura()));
        assertThrows(IllegalArgumentException.class, () -> new Diagnostico(ordem, " ", ordem.getDataAbertura()));
        assertThrows(IllegalArgumentException.class, () -> new Diagnostico(ordem, "Aquecimento", null));
    }
}
