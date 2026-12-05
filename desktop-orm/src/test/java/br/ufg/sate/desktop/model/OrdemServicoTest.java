package br.ufg.sate.desktop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrdemServicoTest {
    private static final Instant ABERTURA = Instant.parse("2026-01-12T13:00:00Z");

    static OrdemServico novaOrdem() {
        var cliente = new Cliente("A", "00123456789", "01", "a@example.test");
        return new OrdemServico(new Equipamento("Tipo", "Marca", "Modelo", "001", cliente), ABERTURA, "Aquecimento");
    }

    @Test void iniciaAbertaComTotalZeroEIdentidadePreservada() {
        var ordem = novaOrdem();
        assertEquals(StatusOrdemServico.ABERTA, ordem.getStatus());
        assertEquals(new BigDecimal("0.00"), ordem.getValorTotal());
        assertNull(ordem.getTecnico());
        assertNull(ordem.getDataConclusao());
        assertEquals(ordem.getId(), new OrdemServico(ordem.getId(), ordem.getEquipamento(), ABERTURA, "Aquecimento").getId());
        assertThrows(IllegalArgumentException.class, () -> new OrdemServico(ordem.getEquipamento(), null, "Aquecimento"));
    }

    @Test void atribuiTecnicoESomaItensSemColecaoOrm() {
        var ordem = novaOrdem();
        var tecnico = new Tecnico("A", "Eletrônica", "01", "t@example.test");
        ordem.atribuirTecnico(tecnico);
        assertSame(tecnico, ordem.getTecnico());
        var servico = new Servico("Limpeza", "Descrição", BigDecimal.TEN);
        ordem.adicionarItem(new ItemOrdemServico(ordem, servico, 2, new BigDecimal("1.10")));
        ordem.adicionarItem(new ItemOrdemServico(ordem, servico, 3, new BigDecimal("1.25")));
        assertEquals(new BigDecimal("5.95"), ordem.calcularValorTotal());
        assertEquals(ordem.calcularValorTotal(), ordem.getValorTotal());
    }

    @Test void rejeitaItemDeOutraOrdemOuIdentidadeRepetida() {
        var ordem = novaOrdem();
        var servico = new Servico("Limpeza", "Descrição", BigDecimal.TEN);
        assertThrows(IllegalArgumentException.class, () -> ordem.adicionarItem(new ItemOrdemServico(novaOrdem(), servico, 1, BigDecimal.TEN)));
        var item = new ItemOrdemServico(ordem, servico, 1, BigDecimal.TEN);
        ordem.adicionarItem(item);
        assertThrows(IllegalArgumentException.class, () -> ordem.adicionarItem(item));
        assertEquals(new BigDecimal("10.00"), ordem.getValorTotal());
    }

    @Test void exigeAprovacaoERegistraConclusaoValida() {
        var ordem = novaOrdem();
        assertThrows(IllegalStateException.class, ordem::aprovarOrcamentoEIniciarManutencao);
        ordem.alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        ordem.alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        assertThrows(IllegalStateException.class, () -> ordem.alterarStatus(StatusOrdemServico.EM_MANUTENCAO));
        ordem.aprovarOrcamentoEIniciarManutencao();
        assertThrows(IllegalStateException.class, () -> ordem.alterarStatus(StatusOrdemServico.CONCLUIDA));
        assertThrows(IllegalArgumentException.class, () -> ordem.concluir(ABERTURA.minusMillis(1)));
        assertNull(ordem.getDataConclusao());
        ordem.concluir(ABERTURA.plusNanos(1234567));
        assertEquals(ABERTURA.plusMillis(1), ordem.getDataConclusao());
        assertEquals(StatusOrdemServico.CONCLUIDA, ordem.getStatus());
        ordem.alterarStatus(StatusOrdemServico.ENTREGUE);
        var servico = new Servico("Limpeza", "Descrição", BigDecimal.TEN);
        assertThrows(IllegalStateException.class, () -> ordem.adicionarItem(new ItemOrdemServico(ordem, servico, 1, BigDecimal.TEN)));
    }

    @Test void cancelaAntesDaManutencaoEImpedeRetorno() {
        var ordem = novaOrdem();
        ordem.alterarStatus(StatusOrdemServico.CANCELADA);
        assertThrows(IllegalStateException.class, () -> ordem.alterarStatus(StatusOrdemServico.ABERTA));
        var manutencao = novaOrdem();
        manutencao.alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        manutencao.alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        manutencao.aprovarOrcamentoEIniciarManutencao();
        assertThrows(IllegalStateException.class, () -> manutencao.alterarStatus(StatusOrdemServico.CANCELADA));
    }

    @Test void rejeitaTotalForaDoLimiteSemAdicionarItem() {
        var ordem = novaOrdem();
        var servico = new Servico("Limpeza", "Descrição", BigDecimal.TEN);
        var item = new ItemOrdemServico(ordem, servico, 2, BigDecimal.valueOf(Long.MAX_VALUE, 2));
        assertThrows(IllegalArgumentException.class, () -> ordem.adicionarItem(item));
        assertTrue(ordem.getItens().isEmpty());
        assertEquals(new BigDecimal("0.00"), ordem.getValorTotal());
    }

    @Test void validaComposicaoCarregadaAntesDePoderAlteraLa() throws Exception {
        var ordem = new OrdemServico();
        var id = java.util.UUID.randomUUID();
        var campoId = Entidade.class.getDeclaredField("id");
        campoId.setAccessible(true);
        campoId.set(ordem, id);
        var total = OrdemServico.class.getDeclaredField("valorTotal");
        total.setAccessible(true);
        total.set(ordem, new BigDecimal("10.00"));
        assertThrows(IllegalStateException.class, ordem::calcularValorTotal);
        assertThrows(IllegalArgumentException.class, () -> ordem.carregarComposicao(List.of(), null));
        var servico = new Servico("Limpeza", "Descrição", BigDecimal.TEN);
        var item = new ItemOrdemServico(ordem, servico, 1, BigDecimal.TEN);
        ordem.carregarComposicao(List.of(item), null);
        assertEquals(new BigDecimal("10.00"), ordem.calcularValorTotal());
        assertThrows(UnsupportedOperationException.class, () -> ordem.getItens().clear());
        assertThrows(IllegalStateException.class, () -> ordem.carregarComposicao(List.of(item), null));
    }
}
